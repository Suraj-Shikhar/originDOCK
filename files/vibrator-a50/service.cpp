// AIDL IVibrator (v1) for the Galaxy A50 on Android 16 GSIs.
// The Samsung vendor only ships a HIDL vibrator, which Android 16 no longer uses.
// This service bridges AIDL calls to the kernel's timed_output node.
#include <aidl/android/hardware/vibrator/BnVibrator.h>
#include <android/binder_manager.h>
#include <android/binder_process.h>
#include <fcntl.h>
#include <unistd.h>
#include <cstdio>
#include <cstring>
#include <string>

using namespace aidl::android::hardware::vibrator;
using ndk::ScopedAStatus;

static const char* kNode = "/sys/class/timed_output/vibrator/enable";

static bool writeNode(int ms) {
    int fd = open(kNode, O_WRONLY | O_CLOEXEC);
    if (fd < 0) return false;
    std::string v = std::to_string(ms);
    bool ok = write(fd, v.c_str(), v.size()) == (ssize_t)v.size();
    close(fd);
    return ok;
}

static ScopedAStatus unsupported() { return ScopedAStatus::fromExceptionCode(EX_UNSUPPORTED_OPERATION); }

class Vibrator : public BnVibrator {
    ScopedAStatus getCapabilities(int32_t* caps) override { *caps = 0; return ScopedAStatus::ok(); }
    ScopedAStatus off() override { return writeNode(0) ? ScopedAStatus::ok() : ScopedAStatus::fromExceptionCode(EX_SERVICE_SPECIFIC); }
    ScopedAStatus on(int32_t ms, const std::shared_ptr<IVibratorCallback>&) override {
        return writeNode(ms) ? ScopedAStatus::ok() : ScopedAStatus::fromExceptionCode(EX_SERVICE_SPECIFIC);
    }
    // No effects/amplitude/composition: the framework falls back to timed on() pulses.
    ScopedAStatus perform(Effect, EffectStrength, const std::shared_ptr<IVibratorCallback>&, int32_t*) override { return unsupported(); }
    ScopedAStatus getSupportedEffects(std::vector<Effect>* r) override { r->clear(); return ScopedAStatus::ok(); }
    ScopedAStatus setAmplitude(float) override { return unsupported(); }
    ScopedAStatus setExternalControl(bool) override { return unsupported(); }
    ScopedAStatus getCompositionDelayMax(int32_t*) override { return unsupported(); }
    ScopedAStatus getCompositionSizeMax(int32_t*) override { return unsupported(); }
    ScopedAStatus getSupportedPrimitives(std::vector<CompositePrimitive>* r) override { r->clear(); return ScopedAStatus::ok(); }
    ScopedAStatus getPrimitiveDuration(CompositePrimitive, int32_t*) override { return unsupported(); }
    ScopedAStatus compose(const std::vector<CompositeEffect>&, const std::shared_ptr<IVibratorCallback>&) override { return unsupported(); }
    ScopedAStatus getSupportedAlwaysOnEffects(std::vector<Effect>* r) override { r->clear(); return ScopedAStatus::ok(); }
    ScopedAStatus alwaysOnEnable(int32_t, Effect, EffectStrength) override { return unsupported(); }
    ScopedAStatus alwaysOnDisable(int32_t) override { return unsupported(); }
};

int main(int argc, char** argv) {
    if (argc > 1 && !strcmp(argv[1], "--test")) {  // self-check: pulse the motor without binder
        bool ok = writeNode(300);
        printf("test pulse: %s\n", ok ? "ok" : strerror(errno));
        return ok ? 0 : 1;
    }
    ABinderProcess_setThreadPoolMaxThreadCount(0);
    auto vib = ndk::SharedRefBase::make<Vibrator>();
    std::string name = std::string(Vibrator::descriptor) + "/default";
    if (AServiceManager_addService(vib->asBinder().get(), name.c_str()) != STATUS_OK) {
        fprintf(stderr, "addService %s failed\n", name.c_str());
        return 1;
    }
    ABinderProcess_joinThreadPool();
    return 1;  // joinThreadPool never returns
}
