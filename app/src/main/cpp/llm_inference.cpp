#include <jni.h>
#include <android/log.h>
#include <string>
#include <vector>
#include <memory>
#include <mutex>
#include "llama.h"
#include "common.h"

#define LOG_TAG "LlamaInference"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

struct LlamaContext {
    llama_model* model;
    llama_context* ctx;
    std::mutex mutex;
    int n_ctx;
    int n_threads;
};

extern "C" JNIEXPORT jlong JNICALL
Java_com_localllm_app_llm_LlamaModel_loadModel(
    JNIEnv* env,
    jobject /* this */,
    jstring modelPath,
    jint nThreads,
    jint contextSize
) {
    const char* path = env->GetStringUTFChars(modelPath, nullptr);
    LOGD("Loading model from: %s", path);

    // Initialize backend
    llama_backend_init();

    // Setup model parameters
    llama_model_params model_params = llama_model_default_params();

    // Load model
    llama_model* model = llama_load_model_from_file(path, model_params);
    env->ReleaseStringUTFChars(modelPath, path);

    if (!model) {
        LOGE("Failed to load model");
        return 0;
    }

    // Setup context parameters
    llama_context_params ctx_params = llama_context_default_params();
    ctx_params.n_ctx = contextSize;
    ctx_params.n_threads = nThreads;
    ctx_params.n_threads_batch = nThreads;

    // Create context
    llama_context* ctx = llama_new_context_with_model(model, ctx_params);

    if (!ctx) {
        LOGE("Failed to create context");
        llama_free_model(model);
        return 0;
    }

    // Create wrapper
    LlamaContext* llamaCtx = new LlamaContext();
    llamaCtx->model = model;
    llamaCtx->ctx = ctx;
    llamaCtx->n_ctx = contextSize;
    llamaCtx->n_threads = nThreads;

    LOGD("Model loaded successfully");
    return reinterpret_cast<jlong>(llamaCtx);
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_localllm_app_llm_LlamaModel_generate(
    JNIEnv* env,
    jobject /* this */,
    jlong modelPtr,
    jstring prompt,
    jint maxTokens,
    jfloat temperature
) {
    if (modelPtr == 0) {
        return env->NewStringUTF("Error: Model not loaded");
    }

    LlamaContext* llamaCtx = reinterpret_cast<LlamaContext*>(modelPtr);
    std::lock_guard<std::mutex> lock(llamaCtx->mutex);

    const char* promptStr = env->GetStringUTFChars(prompt, nullptr);
    LOGD("Generating response for prompt: %.50s...", promptStr);

    // Tokenize prompt
    std::vector<llama_token> tokens_list;
    tokens_list.resize(llamaCtx->n_ctx);

    int n_tokens = llama_tokenize(
        llamaCtx->model,
        promptStr,
        strlen(promptStr),
        tokens_list.data(),
        tokens_list.size(),
        true,  // add_bos
        false  // special
    );

    env->ReleaseStringUTFChars(prompt, promptStr);

    if (n_tokens < 0) {
        LOGE("Failed to tokenize prompt");
        return env->NewStringUTF("Error: Failed to tokenize prompt");
    }

    tokens_list.resize(n_tokens);

    // Prepare batch
    llama_batch batch = llama_batch_init(llamaCtx->n_ctx, 0, 1);

    for (int i = 0; i < n_tokens; i++) {
        llama_batch_add(batch, tokens_list[i], i, { 0 }, false);
    }

    batch.logits[batch.n_tokens - 1] = true;

    // Decode prompt
    if (llama_decode(llamaCtx->ctx, batch) != 0) {
        LOGE("Failed to decode prompt");
        llama_batch_free(batch);
        return env->NewStringUTF("Error: Failed to decode prompt");
    }

    // Generate tokens
    std::string result;
    int n_generated = 0;

    while (n_generated < maxTokens) {
        auto logits = llama_get_logits_ith(llamaCtx->ctx, batch.n_tokens - 1);
        auto n_vocab = llama_n_vocab(llamaCtx->model);

        std::vector<llama_token_data> candidates;
        candidates.reserve(n_vocab);

        for (llama_token token_id = 0; token_id < n_vocab; token_id++) {
            candidates.push_back({token_id, logits[token_id], 0.0f});
        }

        llama_token_data_array candidates_p = {
            candidates.data(),
            candidates.size(),
            false
        };

        // Apply temperature
        llama_sample_temp(llamaCtx->ctx, &candidates_p, temperature);

        // Sample token
        llama_token new_token = llama_sample_token(llamaCtx->ctx, &candidates_p);

        // Check for end of text
        if (llama_token_is_eog(llamaCtx->model, new_token)) {
            break;
        }

        // Convert token to text
        char buf[256];
        int n = llama_token_to_piece(llamaCtx->model, new_token, buf, sizeof(buf), 0, false);

        if (n > 0) {
            result.append(buf, n);
        }

        // Prepare next batch
        llama_batch_clear(batch);
        llama_batch_add(batch, new_token, n_tokens + n_generated, { 0 }, true);

        if (llama_decode(llamaCtx->ctx, batch) != 0) {
            LOGE("Failed to decode token");
            break;
        }

        n_generated++;
    }

    llama_batch_free(batch);

    LOGD("Generated %d tokens", n_generated);
    return env->NewStringUTF(result.c_str());
}

extern "C" JNIEXPORT void JNICALL
Java_com_localllm_app_llm_LlamaModel_unload(
    JNIEnv* env,
    jobject /* this */,
    jlong modelPtr
) {
    if (modelPtr == 0) {
        return;
    }

    LlamaContext* llamaCtx = reinterpret_cast<LlamaContext*>(modelPtr);

    LOGD("Unloading model");

    if (llamaCtx->ctx) {
        llama_free(llamaCtx->ctx);
    }

    if (llamaCtx->model) {
        llama_free_model(llamaCtx->model);
    }

    delete llamaCtx;

    llama_backend_free();

    LOGD("Model unloaded successfully");
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_localllm_app_llm_LlamaModel_getModelInfo(
    JNIEnv* env,
    jobject /* this */,
    jlong modelPtr
) {
    if (modelPtr == 0) {
        return env->NewStringUTF("Error: Model not loaded");
    }

    LlamaContext* llamaCtx = reinterpret_cast<LlamaContext*>(modelPtr);

    char desc[512];
    llama_model_desc(llamaCtx->model, desc, sizeof(desc));

    std::string info = "Model: ";
    info += desc;
    info += "\nContext Size: " + std::to_string(llamaCtx->n_ctx);
    info += "\nThreads: " + std::to_string(llamaCtx->n_threads);

    return env->NewStringUTF(info.c_str());
}
