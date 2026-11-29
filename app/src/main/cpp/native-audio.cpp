// jni headers & AAudio low-latency engine implementation
#include <jni.h>
#include <string>
#include <android/log.h>
#include <aaudio/AAudio.h>
#include <vector>
#include <cmath>

#ifndef M_PI
#define M_PI 3.14159265358979323846
#endif

#define LOG_TAG "NativeAudioEngine"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

static int currentVoiceMode = 0; // 0: Normal, 1: Female, 2: Child, 3: Robot
static float phase = 0.0f;

// Simple DSP Transformations on PCM Buffer
void processAudioStream(int16_t* audioData, int numFrames, int mode) {
    for (int i = 0; i < numFrames; ++i) {
        float sample = (float)audioData[i] / 32768.0f;

        if (mode == 1) { // Female: Simple high-pass flavor & frequency scaling approximation
            sample *= 1.2f;
            // Formant shift simulation via soft clipping / polynomial shaping
            sample = tanhf(sample * 1.5f);
        } else if (mode == 2) { // Child: Pitch multiplier effect via compression curve
            sample = sinf(sample * 2.0f) * 0.9f;
        } else if (mode == 3) { // Robot: Ring Modulation
            float modulator = sinf(phase);
            phase += 0.15f;
            if (phase > 2.0f * M_PI) phase -= 2.0f * M_PI;
            sample *= modulator;
        }

        // Clamp & convert back to 16-bit PCM
        if (sample > 1.0f) sample = 1.0f;
        if (sample < -1.0f) sample = -1.0f;
        audioData[i] = (int16_t)(sample * 32767.0f);
    }
}

extern "C" {

JNIEXPORT void JNICALL
Java_com_voice_shizuku_RealtimeAudioService_nativeSetVoiceMode(JNIEnv* env, jobject thiz, jint mode) {
    currentVoiceMode = mode;
    LOGI("Native voice mode updated to: %d", mode);
}

JNIEXPORT jboolean JNICALL
Java_com_voice_shizuku_RealtimeAudioService_nativeProcessBuffer(JNIEnv* env, jobject thiz, jshortArray buffer, jint size) {
    jshort* elements = env->GetShortArrayElements(buffer, nullptr);
    if (elements == nullptr) return JNI_FALSE;

    processAudioStream(elements, size, currentVoiceMode);

    env->ReleaseShortArrayElements(buffer, elements, 0);
    return JNI_TRUE;
}

}
