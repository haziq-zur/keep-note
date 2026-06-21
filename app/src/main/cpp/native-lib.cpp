#include <jni.h>
#include <algorithm>
#include <cstdint>
#include <cctype>
#include <fstream>
#include <sstream>
#include <string>
#include <vector>

namespace keep_note {

struct NativeNote {
    std::string id;
    std::string title;
    std::string content;
    std::int64_t timestamp;
};

static bool readTextFile(const std::string& filePath, std::string* outContents);
static bool writeTextFile(const std::string& filePath, const std::string& contents);

static std::string escapeField(const std::string& value) {
    std::string escaped;
    escaped.reserve(value.size());

    for (char c : value) {
        if (c == '\\') {
            escaped += "\\\\";
        } else if (c == '\t') {
            escaped += "\\t";
        } else if (c == '\n') {
            escaped += "\\n";
        } else {
            escaped += c;
        }
    }

    return escaped;
}

static std::string unescapeField(const std::string& value) {
    std::string unescaped;
    unescaped.reserve(value.size());

    bool escaped = false;
    for (char c : value) {
        if (escaped) {
            if (c == 't') {
                unescaped += '\t';
            } else if (c == 'n') {
                unescaped += '\n';
            } else {
                unescaped += c;
            }
            escaped = false;
            continue;
        }

        if (c == '\\') {
            escaped = true;
        } else {
            unescaped += c;
        }
    }

    if (escaped) {
        unescaped += '\\';
    }

    return unescaped;
}

static std::vector<std::string> splitEscaped(const std::string& line, char delimiter) {
    std::vector<std::string> fields;
    std::string current;
    bool escaped = false;

    for (char c : line) {
        if (escaped) {
            current += '\\';
            current += c;
            escaped = false;
            continue;
        }

        if (c == '\\') {
            escaped = true;
            continue;
        }

        if (c == delimiter) {
            fields.push_back(unescapeField(current));
            current.clear();
        } else {
            current += c;
        }
    }

    if (escaped) {
        current += '\\';
    }

    fields.push_back(unescapeField(current));
    return fields;
}

static std::string serializeNote(const NativeNote& note) {
    std::ostringstream builder;
    builder << escapeField(note.id) << '\t'
            << escapeField(note.title) << '\t'
            << escapeField(note.content) << '\t'
            << note.timestamp;
    return builder.str();
}

static bool tryDeserializeNote(const std::string& line, NativeNote* outNote) {
    if (!outNote || line.empty()) {
        return false;
    }

    const std::vector<std::string> fields = splitEscaped(line, '\t');
    if (fields.size() != 4) {
        return false;
    }

    try {
        outNote->id = fields[0];
        outNote->title = fields[1];
        outNote->content = fields[2];
        outNote->timestamp = std::stoll(fields[3]);
    } catch (...) {
        return false;
    }

    return true;
}

static std::string serializeNotes(const std::vector<NativeNote>& notes) {
    std::ostringstream builder;
    for (std::size_t i = 0; i < notes.size(); ++i) {
        builder << serializeNote(notes[i]);
        if (i + 1 < notes.size()) {
            builder << '\n';
        }
    }
    return builder.str();
}

static std::vector<NativeNote> deserializeNotes(const std::string& payload) {
    std::vector<NativeNote> notes;
    std::istringstream input(payload);
    std::string line;

    while (std::getline(input, line)) {
        NativeNote note;
        if (tryDeserializeNote(line, &note)) {
            notes.push_back(note);
        }
    }

    return notes;
}

static bool loadNotesFromFile(const std::string& filePath, std::vector<NativeNote>* outNotes) {
    if (!outNotes) {
        return false;
    }

    std::string payload;
    if (!readTextFile(filePath, &payload)) {
        outNotes->clear();
        return true;
    }

    *outNotes = deserializeNotes(payload);
    return true;
}

static bool persistNotesToFile(const std::string& filePath, const std::vector<NativeNote>& notes) {
    return writeTextFile(filePath, serializeNotes(notes));
}

static std::string toLowerCopy(const std::string& value) {
    std::string lowered = value;
    std::transform(lowered.begin(), lowered.end(), lowered.begin(),
                   [](unsigned char c) { return static_cast<char>(std::tolower(c)); });
    return lowered;
}

static bool containsQuery(const NativeNote& note, const std::string& loweredQuery) {
    if (loweredQuery.empty()) {
        return true;
    }

    const std::string loweredTitle = toLowerCopy(note.title);
    const std::string loweredContent = toLowerCopy(note.content);
    return loweredTitle.find(loweredQuery) != std::string::npos ||
           loweredContent.find(loweredQuery) != std::string::npos;
}

static std::string jsonEscape(const std::string& value) {
    std::string escaped;
    escaped.reserve(value.size() + 8);

    for (char c : value) {
        if (c == '\\') {
            escaped += "\\\\";
        } else if (c == '"') {
            escaped += "\\\"";
        } else if (c == '\n') {
            escaped += "\\n";
        } else if (c == '\r') {
            escaped += "\\r";
        } else if (c == '\t') {
            escaped += "\\t";
        } else {
            escaped += c;
        }
    }

    return escaped;
}

static std::string notesToJson(const std::vector<NativeNote>& notes) {
    std::ostringstream json;
    json << '[';

    for (std::size_t i = 0; i < notes.size(); ++i) {
        const NativeNote& note = notes[i];
        json << "{\"id\":\"" << jsonEscape(note.id)
             << "\",\"title\":\"" << jsonEscape(note.title)
             << "\",\"content\":\"" << jsonEscape(note.content)
             << "\",\"timestamp\":" << note.timestamp
             << '}';

        if (i + 1 < notes.size()) {
            json << ',';
        }
    }

    json << ']';
    return json.str();
}

static bool readTextFile(const std::string& filePath, std::string* outContents) {
    if (!outContents) {
        return false;
    }

    std::ifstream input(filePath, std::ios::in | std::ios::binary);
    if (!input.is_open()) {
        outContents->clear();
        return false;
    }

    std::ostringstream buffer;
    buffer << input.rdbuf();
    *outContents = buffer.str();
    return true;
}

static bool writeTextFile(const std::string& filePath, const std::string& contents) {
    std::ofstream output(filePath, std::ios::out | std::ios::binary | std::ios::trunc);
    if (!output.is_open()) {
        return false;
    }

    output << contents;
    return output.good();
}

static std::string toUtf8String(JNIEnv* env, jstring javaString) {
    if (!env || !javaString) {
        return "";
    }

    const char* utfChars = env->GetStringUTFChars(javaString, nullptr);
    if (!utfChars) {
        return "";
    }

    std::string result(utfChars);
    env->ReleaseStringUTFChars(javaString, utfChars);
    return result;
}

}  // namespace keep_note

extern "C" JNIEXPORT jstring JNICALL
Java_com_keep_1note_MainActivity_stringFromJNI(
        JNIEnv* env,
        jobject /* this */) {
    std::string hello = "Hello from C++";
    return env->NewStringUTF(hello.c_str());
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_keep_1note_NoteManager_nativeLoadSerializedNotes(
        JNIEnv* env,
        jclass,
        jstring filePath) {
    const std::string nativePath = keep_note::toUtf8String(env, filePath);
    std::string payload;
    if (!keep_note::readTextFile(nativePath, &payload)) {
        return env->NewStringUTF("");
    }

    // Normalizes malformed lines and enforces the phase-1 note schema.
    const std::vector<keep_note::NativeNote> notes = keep_note::deserializeNotes(payload);
    const std::string normalized = keep_note::serializeNotes(notes);
    return env->NewStringUTF(normalized.c_str());
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_keep_1note_NoteManager_nativeSaveSerializedNotes(
        JNIEnv* env,
        jclass,
        jstring filePath,
        jstring payload) {
    const std::string nativePath = keep_note::toUtf8String(env, filePath);
    const std::string serialized = keep_note::toUtf8String(env, payload);

    const std::vector<keep_note::NativeNote> notes = keep_note::deserializeNotes(serialized);
    const std::string normalized = keep_note::serializeNotes(notes);
    const bool didWrite = keep_note::writeTextFile(nativePath, normalized);
    return didWrite ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_keep_1note_NoteManager_nativeCreateNote(
        JNIEnv* env,
        jclass,
        jstring filePath,
        jstring id,
        jstring title,
        jstring content,
        jlong timestamp) {
    const std::string nativePath = keep_note::toUtf8String(env, filePath);

    std::vector<keep_note::NativeNote> notes;
    if (!keep_note::loadNotesFromFile(nativePath, &notes)) {
        return JNI_FALSE;
    }

    keep_note::NativeNote note;
    note.id = keep_note::toUtf8String(env, id);
    note.title = keep_note::toUtf8String(env, title);
    note.content = keep_note::toUtf8String(env, content);
    note.timestamp = static_cast<std::int64_t>(timestamp);

    notes.push_back(note);
    return keep_note::persistNotesToFile(nativePath, notes) ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_keep_1note_NoteManager_nativeUpdateNote(
        JNIEnv* env,
        jclass,
        jstring filePath,
        jstring id,
        jstring title,
        jstring content,
        jlong timestamp) {
    const std::string nativePath = keep_note::toUtf8String(env, filePath);
    const std::string noteId = keep_note::toUtf8String(env, id);

    std::vector<keep_note::NativeNote> notes;
    if (!keep_note::loadNotesFromFile(nativePath, &notes)) {
        return JNI_FALSE;
    }

    bool updated = false;
    for (keep_note::NativeNote& note : notes) {
        if (note.id == noteId) {
            note.title = keep_note::toUtf8String(env, title);
            note.content = keep_note::toUtf8String(env, content);
            note.timestamp = static_cast<std::int64_t>(timestamp);
            updated = true;
            break;
        }
    }

    if (!updated) {
        return JNI_FALSE;
    }

    return keep_note::persistNotesToFile(nativePath, notes) ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_keep_1note_NoteManager_nativeDeleteNote(
        JNIEnv* env,
        jclass,
        jstring filePath,
        jstring id) {
    const std::string nativePath = keep_note::toUtf8String(env, filePath);
    const std::string noteId = keep_note::toUtf8String(env, id);

    std::vector<keep_note::NativeNote> notes;
    if (!keep_note::loadNotesFromFile(nativePath, &notes)) {
        return JNI_FALSE;
    }

    const std::size_t previousSize = notes.size();
    notes.erase(
            std::remove_if(notes.begin(), notes.end(),
                           [&noteId](const keep_note::NativeNote& note) {
                               return note.id == noteId;
                           }),
            notes.end());

    if (notes.size() == previousSize) {
        return JNI_FALSE;
    }

    return keep_note::persistNotesToFile(nativePath, notes) ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_keep_1note_NoteManager_nativeSearchNotes(
        JNIEnv* env,
        jclass,
        jstring filePath,
        jstring query) {
    const std::string nativePath = keep_note::toUtf8String(env, filePath);
    const std::string loweredQuery = keep_note::toLowerCopy(keep_note::toUtf8String(env, query));

    std::vector<keep_note::NativeNote> notes;
    if (!keep_note::loadNotesFromFile(nativePath, &notes)) {
        return env->NewStringUTF("");
    }

    std::vector<keep_note::NativeNote> filtered;
    filtered.reserve(notes.size());

    for (const keep_note::NativeNote& note : notes) {
        if (keep_note::containsQuery(note, loweredQuery)) {
            filtered.push_back(note);
        }
    }

    const std::string payload = keep_note::serializeNotes(filtered);
    return env->NewStringUTF(payload.c_str());
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_keep_1note_NoteManager_nativeLoadNotesJson(
        JNIEnv* env,
        jclass,
        jstring filePath) {
    const std::string nativePath = keep_note::toUtf8String(env, filePath);

    std::vector<keep_note::NativeNote> notes;
    if (!keep_note::loadNotesFromFile(nativePath, &notes)) {
        return env->NewStringUTF("[]");
    }

    const std::string payload = keep_note::notesToJson(notes);
    return env->NewStringUTF(payload.c_str());
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_keep_1note_NoteManager_nativeSearchNotesJson(
        JNIEnv* env,
        jclass,
        jstring filePath,
        jstring query) {
    const std::string nativePath = keep_note::toUtf8String(env, filePath);
    const std::string loweredQuery = keep_note::toLowerCopy(keep_note::toUtf8String(env, query));

    std::vector<keep_note::NativeNote> notes;
    if (!keep_note::loadNotesFromFile(nativePath, &notes)) {
        return env->NewStringUTF("[]");
    }

    std::vector<keep_note::NativeNote> filtered;
    filtered.reserve(notes.size());
    for (const keep_note::NativeNote& note : notes) {
        if (keep_note::containsQuery(note, loweredQuery)) {
            filtered.push_back(note);
        }
    }

    const std::string payload = keep_note::notesToJson(filtered);
    return env->NewStringUTF(payload.c_str());
}