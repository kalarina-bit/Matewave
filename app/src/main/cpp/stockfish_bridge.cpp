// Runs Stockfish's UCI loop on its own thread. Its standard input and output are pipes:
// the app writes commands to one and reads the engine's replies from the other.

#include <jni.h>
#include <unistd.h>
#include <mutex>
#include <thread>

int sf_main(int argc, char* argv[]);

namespace {

std::mutex startLock;
int commandFd = -1;
int replyFd = -1;

bool startEngine() {
    std::lock_guard<std::mutex> guard(startLock);
    if (commandFd >= 0) return true;

    int toEngine[2];
    int fromEngine[2];
    if (pipe(toEngine) != 0) return false;
    if (pipe(fromEngine) != 0) {
        close(toEngine[0]);
        close(toEngine[1]);
        return false;
    }
    if (dup2(toEngine[0], STDIN_FILENO) < 0 || dup2(fromEngine[1], STDOUT_FILENO) < 0) {
        close(toEngine[0]); close(toEngine[1]);
        close(fromEngine[0]); close(fromEngine[1]);
        return false;
    }
    close(toEngine[0]);
    close(fromEngine[1]);
    commandFd = toEngine[1];
    replyFd = fromEngine[0];

    std::thread([] {
        static char name[] = "stockfish";
        char* argv[] = { name, nullptr };
        sf_main(1, argv);
    }).detach();
    return true;
}

} // namespace

extern "C" JNIEXPORT jintArray JNICALL
Java_cc_skysparkle_matewave_analysis_StockfishNative_start(JNIEnv* env, jobject) {
    if (!startEngine()) return nullptr;
    jintArray fds = env->NewIntArray(2);
    if (fds == nullptr) return nullptr;
    jint values[2] = { replyFd, commandFd };
    env->SetIntArrayRegion(fds, 0, 2, values);
    return fds;
}
