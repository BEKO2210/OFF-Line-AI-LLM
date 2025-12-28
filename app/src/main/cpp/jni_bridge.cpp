#include <jni.h>
#include <string>

extern "C" JNIEXPORT jstring JNICALL
Java_com_localllm_app_llm_LlamaModel_getVersion(
    JNIEnv* env,
    jobject /* this */
) {
    return env->NewStringUTF("LocalLLM v1.0.0 with llama.cpp");
}

extern "C" JNIEXPORT jint JNICALL
Java_com_localllm_app_llm_LlamaModel_getRecommendedThreads(
    JNIEnv* env,
    jobject /* this */
) {
    // Get number of CPU cores
    long num_cores = sysconf(_SC_NPROCESSORS_ONLN);

    // Use half of available cores for inference
    int recommended = (num_cores > 2) ? num_cores / 2 : 1;

    return recommended;
}
