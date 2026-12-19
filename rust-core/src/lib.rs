use jni::objects::JClass;
use jni::sys::{jint, jstring};
use jni::JNIEnv;

#[no_mangle]
pub extern "system" fn Java_app_sajapadaria_manuschat_RustCore_nativeVersion(env: JNIEnv, _class: JClass) -> jstring {
    env.new_string("rust-core/0.1.0").expect("JNI string").into_raw()
}

#[no_mangle]
pub extern "system" fn Java_app_sajapadaria_manuschat_RustCore_clampHistoryLimit(_env: JNIEnv, _class: JClass, value: jint) -> jint {
    value.clamp(1, 100)
}
