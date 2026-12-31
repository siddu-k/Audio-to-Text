use jni::objects::{JClass, JFloatArray, JObject, JString, JValue};
use jni::sys::{jint, jstring};
use jni::JNIEnv;
use std::path::Path;
use std::sync::atomic::{AtomicBool, Ordering};
use tinyasr::{Models, Transcription, Word, DEFAULT_BEAM};

static CANCEL_FLAG: AtomicBool = AtomicBool::new(false);

fn escape_json(s: &str) -> String {
    let mut out = String::with_capacity(s.len() + 8);
    for ch in s.chars() {
        match ch {
            '"' => out.push_str("\\\""),
            '\\' => out.push_str("\\\\"),
            '\n' => out.push_str("\\n"),
            '\r' => out.push_str("\\r"),
            '\t' => out.push_str("\\t"),
            c if (c as u32) < 0x20 => {
                out.push_str(&format!("\\u{:04x}", c as u32));
            }
            c => out.push(c),
        }
    }
    out
}

fn error_json(msg: &str) -> String {
    format!("{{\"ok\":false,\"error\":\"{}\"}}", escape_json(msg))
}

fn build_text(words: &[Word]) -> String {
    let mut out = String::new();
    for (idx, w) in words.iter().enumerate() {
        if w.text == "\n" || w.text == "\n\n" {
            out.push_str(&w.text);
            continue;
        }
        if idx > 0 && !w.join && !out.ends_with('\n') && !out.is_empty() {
            out.push(' ');
        }
        out.push_str(&w.text);
    }
    out.trim().to_string()
}

fn result_json(lang: &str, words: &[Word]) -> String {
    let text = build_text(words);
    let mut json = String::with_capacity(text.len() * 3 + 128);
    json.push_str("{\"ok\":true,\"lang\":\"");
    json.push_str(&escape_json(lang));
    json.push_str("\",\"text\":\"");
    json.push_str(&escape_json(&text));
    json.push_str("\",\"words\":[");
    for (i, w) in words.iter().enumerate() {
        if i > 0 {
            json.push(',');
        }
        json.push_str(&format!(
            "{{\"t\":\"{}\",\"s\":{:.3},\"e\":{:.3},\"j\":{}}}",
            escape_json(&w.text),
            w.start,
            w.end,
            if w.join { "true" } else { "false" }
        ));
    }
    json.push_str("]}");
    json
}

fn make_jstring(env: &mut JNIEnv, s: &str) -> jstring {
    env.new_string(s)
        .map(|js| js.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

fn get_string(env: &mut JNIEnv, s: &JString) -> Result<String, String> {
    if s.is_null() {
        return Ok(String::new());
    }
    env.get_string(s)
        .map(|js| js.into())
        .map_err(|e| format!("JNI string error: {e}"))
}

fn notify_progress(env: &mut JNIEnv, listener: &JObject, pct: f32) {
    if listener.is_null() {
        return;
    }
    let clamped = pct.clamp(0.0, 1.0);
    let _ = env.call_method(listener, "onProgress", "(F)V", &[JValue::Float(clamped)]);
    if env.exception_check().unwrap_or(false) {
        let _ = env.exception_clear();
    }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_animide_audiototext_asr_TinyAsrNative_nativeVersion(
    _env: JNIEnv,
    _class: JClass,
) -> jint {
    tinyasr::version() as jint
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_animide_audiototext_asr_TinyAsrNative_nativeCancel(
    _env: JNIEnv,
    _class: JClass,
) {
    CANCEL_FLAG.store(true, Ordering::SeqCst);
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_animide_audiototext_asr_TinyAsrNative_nativeDetectLanguage(
    mut env: JNIEnv,
    _class: JClass,
    lid_path: JString,
    vad_path: JString,
    samples: JFloatArray,
    candidates_csv: JString,
) -> jstring {
    let lid_p = match get_string(&mut env, &lid_path) {
        Ok(v) => v,
        Err(e) => return make_jstring(&mut env, &error_json(&e)),
    };
    let vad_p = match get_string(&mut env, &vad_path) {
        Ok(v) => v,
        Err(e) => return make_jstring(&mut env, &error_json(&e)),
    };
    let cands_str = match get_string(&mut env, &candidates_csv) {
        Ok(v) => v,
        Err(e) => return make_jstring(&mut env, &error_json(&e)),
    };

    let len = match env.get_array_length(&samples) {
        Ok(l) => l as usize,
        Err(e) => return make_jstring(&mut env, &error_json(&format!("array len: {e}"))),
    };
    let mut pcm = vec![0.0f32; len];
    if let Err(e) = env.get_float_array_region(&samples, 0, &mut pcm) {
        return make_jstring(&mut env, &error_json(&format!("array read: {e}")));
    }

    let lid_bytes = match std::fs::read(&lid_p) {
        Ok(b) => b,
        Err(e) => return make_jstring(&mut env, &error_json(&format!("read tinylid: {e}"))),
    };
    let mut lid = match tinyasr::lid::Model::from_bytes(&lid_bytes) {
        Ok(m) => m,
        Err(e) => return make_jstring(&mut env, &error_json(&format!("load tinylid: {e}"))),
    };

    if !vad_p.is_empty() && Path::new(&vad_p).exists() {
        if let Ok(vad_bytes) = std::fs::read(&vad_p) {
            let _ = lid.set_vad(&vad_bytes);
        }
    }

    let cand_vec: Vec<&str> = cands_str
        .split(',')
        .map(|s| s.trim())
        .filter(|s| !s.is_empty())
        .collect();

    let detected = lid.detect(&pcm, &cand_vec);
    match detected {
        Some((lang, prob)) => {
            let out = format!(
                "{{\"ok\":true,\"lang\":\"{}\",\"prob\":{:.4}}}",
                escape_json(&lang),
                prob
            );
            make_jstring(&mut env, &out)
        }
        None => make_jstring(&mut env, &error_json("No speech detected for language ID")),
    }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_animide_audiototext_asr_TinyAsrNative_nativeTranscribeFile(
    mut env: JNIEnv,
    _class: JClass,
    asr_path: JString,
    vad_path: JString,
    para_path: JString,
    lang_code: JString,
    samples: JFloatArray,
    threads: jint,
    listener: JObject,
) -> jstring {
    CANCEL_FLAG.store(false, Ordering::SeqCst);

    let asr_p = match get_string(&mut env, &asr_path) {
        Ok(v) => v,
        Err(e) => return make_jstring(&mut env, &error_json(&e)),
    };
    let vad_p = match get_string(&mut env, &vad_path) {
        Ok(v) => v,
        Err(e) => return make_jstring(&mut env, &error_json(&e)),
    };
    let para_p = match get_string(&mut env, &para_path) {
        Ok(v) => v,
        Err(e) => return make_jstring(&mut env, &error_json(&e)),
    };
    let lang = match get_string(&mut env, &lang_code) {
        Ok(v) => v,
        Err(e) => return make_jstring(&mut env, &error_json(&e)),
    };

    let len = match env.get_array_length(&samples) {
        Ok(l) => l as usize,
        Err(e) => return make_jstring(&mut env, &error_json(&format!("array len: {e}"))),
    };
    if len == 0 {
        return make_jstring(&mut env, &error_json("Audio contains no samples"));
    }

    let mut pcm = vec![0.0f32; len];
    if let Err(e) = env.get_float_array_region(&samples, 0, &mut pcm) {
        return make_jstring(&mut env, &error_json(&format!("array read: {e}")));
    }

    notify_progress(&mut env, &listener, 0.05);

    let mut models = match Models::load_file(&asr_p, &vad_p) {
        Ok(m) => m,
        Err(e) => return make_jstring(&mut env, &error_json(&format!("Model load failed: {e}"))),
    };

    if !para_p.is_empty() && Path::new(&para_p).exists() {
        let _ = models.set_para_file(Some(Path::new(&para_p)));
    }

    let num_threads = (threads.max(1) as usize).min(4);
    models.set_threads(num_threads);

    notify_progress(&mut env, &listener, 0.12);

    let mut tr = match Transcription::new(&models, &lang, DEFAULT_BEAM) {
        Ok(t) => t,
        Err(e) => return make_jstring(&mut env, &error_json(&format!("Init transcription failed: {e}"))),
    };

    let resolved_lang = tr.lang().to_string();
    let total_secs = (len as f32 / 16000.0).max(0.01);

    // Feed audio in 20-second chunks so progress updates smoothly and memory stays tiny
    const CHUNK_SAMPLES: usize = 16000 * 20;
    let mut all_words: Vec<Word> = Vec::new();

    for chunk in pcm.chunks(CHUNK_SAMPLES) {
        if CANCEL_FLAG.load(Ordering::SeqCst) {
            return make_jstring(&mut env, &error_json("CANCELLED"));
        }
        tr.push(chunk);
        while let Some(piece) = tr.next() {
            if CANCEL_FLAG.load(Ordering::SeqCst) {
                return make_jstring(&mut env, &error_json("CANCELLED"));
            }
            all_words.extend(piece);
            let frac = (tr.position() / total_secs).clamp(0.0, 1.0);
            notify_progress(&mut env, &listener, 0.12 + frac * 0.85);
        }
    }

    tr.finish();
    while let Some(piece) = tr.next() {
        if CANCEL_FLAG.load(Ordering::SeqCst) {
            return make_jstring(&mut env, &error_json("CANCELLED"));
        }
        all_words.extend(piece);
        let frac = (tr.position() / total_secs).clamp(0.0, 1.0);
        notify_progress(&mut env, &listener, 0.12 + frac * 0.85);
    }

    notify_progress(&mut env, &listener, 1.0);
    let out = result_json(&resolved_lang, &all_words);
    make_jstring(&mut env, &out)
}
