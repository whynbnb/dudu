const std = @import("std");
const c = @import("c");

const allocator = std.heap.c_allocator;
var log_path_buf: [512]u8 = undefined;
var log_path_len: usize = 0;
var locked = std.atomic.Value(bool).init(false);

fn lock() void {
    while (locked.swap(true, .acquire)) {
        std.atomic.spinLoopHint();
    }
}

fn unlock() void {
    locked.store(false, .release);
}

pub fn setPath(path: []const u8) void {
    lock();
    defer unlock();
    if (path.len == 0 or path.len >= log_path_buf.len) {
        log_path_len = 0;
        return;
    }
    @memcpy(log_path_buf[0..path.len], path);
    log_path_buf[path.len] = 0;
    log_path_len = path.len;
}

pub fn append(prio: c_int, tag: []const u8, line: []const u8) void {
    lock();
    defer unlock();
    if (log_path_len == 0) return;
    const path_z: [*c]const u8 = @ptrCast(&log_path_buf);
    const file = c.fopen(path_z, "a") orelse return;
    defer _ = c.fclose(file);
    const level: u8 = switch (prio) {
        c.ANDROID_LOG_ERROR, c.ANDROID_LOG_FATAL => 'E',
        c.ANDROID_LOG_WARN => 'W',
        c.ANDROID_LOG_INFO => 'I',
        c.ANDROID_LOG_DEBUG => 'D',
        else => 'V',
    };
    var prefix_buf: [1]u8 = .{level};
    _ = c.fwrite(&prefix_buf, 1, 1, file);
    _ = c.fwrite(" ", 1, 1, file);
    if (tag.len > 0) _ = c.fwrite(tag.ptr, 1, tag.len, file);
    _ = c.fwrite(" ", 1, 1, file);
    if (line.len > 0) _ = c.fwrite(line.ptr, 1, line.len, file);
    const newline: [1]u8 = .{'\n'};
    _ = c.fwrite(&newline, 1, 1, file);
}

fn jniDupString(env: *c.JNIEnv, s: c.jstring) ?[]u8 {
    if (s == null) return null;
    const chars = env.*.*.GetStringUTFChars.?(env, s, null);
    if (chars == null) return null;
    defer env.*.*.ReleaseStringUTFChars.?(env, s, chars);
    return allocator.dupe(u8, std.mem.span(chars)) catch null;
}

export fn Java_me_whynbnb_dudu_service_logging_NativeDiagnosticLog_nativeSetLogPath(
    env: *c.JNIEnv,
    thiz: c.jobject,
    j_path: c.jstring,
) callconv(.c) void {
    _ = thiz;
    if (j_path == null) {
        setPath("");
        return;
    }
    const path = jniDupString(env, j_path) orelse {
        setPath("");
        return;
    };
    defer allocator.free(path);
    setPath(path);
}
