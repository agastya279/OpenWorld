/* Minimal ZIP central-directory extractor using inflate.h (no zlib / OS archiver needed). */
#ifndef OW_ZIPREAD_H
#define OW_ZIPREAD_H

#include "inflate.h"
#include <errno.h>
#include <wchar.h>

#ifdef _WIN32
#include <windows.h>
#include <direct.h>
static int ow_mkdir_wide(const wchar_t *path) {
    wchar_t buf[2048];
    size_t n = wcslen(path);
    if (n >= 2048) return -1;
    memcpy(buf, path, (n + 1) * sizeof(wchar_t));
    for (size_t i = 1; i < n; i++) {
        if (buf[i] == '/' || buf[i] == '\\') {
            buf[i] = '\0';
            _wmkdir(buf);
            buf[i] = '/';
        }
    }
    return _wmkdir(buf) == 0 || errno == EEXIST ? 0 : -1;
}
static int ow_mkdir_p(const char *path) {
    wchar_t wpath[2048];
    MultiByteToWideChar(CP_UTF8, 0, path, -1, wpath, 2048);
    return ow_mkdir_wide(wpath);
}
static FILE *ow_open_out(const char *path) {
    wchar_t wpath[1024];
    MultiByteToWideChar(CP_UTF8, 0, path, -1, wpath, 1024);
    return _wfopen(wpath, L"wb");
}
#else
#include <sys/stat.h>
#include <errno.h>
static int ow_mkdir_p(const char *path) {
    char buf[1024];
    size_t n = strlen(path);
    if (n >= sizeof(buf)) return -1;
    memcpy(buf, path, n + 1);
    for (size_t i = 1; i < n; i++) {
        if (buf[i] == '/') {
            buf[i] = '\0';
            mkdir(buf, 0755);
            buf[i] = '/';
        }
    }
    return mkdir(buf, 0755) == 0 || errno == EEXIST ? 0 : -1;
}
static FILE *ow_open_out(const char *path) { return fopen(path, "wb"); }
#endif

static inline uint16_t ow_rd16(const uint8_t *p) { return (uint16_t)(p[0] | (p[1] << 8)); }
static inline uint32_t ow_rd32(const uint8_t *p) {
    return (uint32_t)p[0] | ((uint32_t)p[1] << 8) | ((uint32_t)p[2] << 16) | ((uint32_t)p[3] << 24);
}

typedef void (*OwProgress)(const char *name, int percent);

/* Extracts a complete ZIP archive from memory into dest (UTF-8 path). Returns 0 on success. */
static int ow_extract_zip(const uint8_t *data, size_t len, const char *dest, OwProgress progress) {
    if (len < 22) return -1;
    size_t searchStart = len - 22;
    if (searchStart > 65557) searchStart = len - 65557;
    size_t eocd = 0;
    int found = 0;
    for (size_t i = len - 22; ; i--) {
        if (ow_rd32(data + i) == 0x06054b50u) { eocd = i; found = 1; break; }
        if (i == searchStart) break;
    }
    if (!found) return -2;
    uint16_t entries = ow_rd16(data + eocd + 10);
    uint32_t cdSize = ow_rd32(data + eocd + 12);
    uint32_t cdOff = ow_rd32(data + eocd + 16);
    if ((size_t)cdOff + cdSize > len) return -3;

    size_t pos = cdOff;
    for (uint16_t e = 0; e < entries; e++) {
        if (pos + 46 > len || ow_rd32(data + pos) != 0x02014b50u) return -4;
        uint16_t method = ow_rd16(data + pos + 10);
        uint32_t crc = ow_rd32(data + pos + 16);
        uint32_t comp = ow_rd32(data + pos + 20);
        uint32_t uncomp = ow_rd32(data + pos + 24);
        uint16_t nameLen = ow_rd16(data + pos + 28);
        uint16_t extraLen = ow_rd16(data + pos + 30);
        uint16_t commentLen = ow_rd16(data + pos + 32);
        uint32_t localOff = ow_rd32(data + pos + 42);
        const char *name = (const char *)(data + pos + 46);
        pos += 46u + nameLen + extraLen + commentLen;

        if (nameLen == 0 || nameLen >= 1024) return -5;
        char clean[1024];
        memcpy(clean, name, nameLen);
        clean[nameLen] = '\0';
        /* Reject unsafe paths; our own archive only contains relative files. */
        if (clean[0] == '/' || clean[0] == '\\' || strstr(clean, "..")
                || (clean[1] == ':' && clean[2] == '\\')) return -6;
        if (clean[nameLen - 1] == '/') continue;

        if ((size_t)localOff + 30 > len || ow_rd32(data + localOff) != 0x04034b50u) return -7;
        uint16_t lName = ow_rd16(data + localOff + 26);
        uint16_t lExtra = ow_rd16(data + localOff + 28);
        size_t dataOff = (size_t)localOff + 30u + lName + lExtra;
        if (dataOff + comp > len) return -8;

        if (progress) progress(clean, (int)(e * 100 / (entries ? entries : 1)));

        if (method == 0) {
            /* Stored entry */
        } else if (method == 8) {
            OwInflate s;
            if (ow_inflate_raw(&s, data + dataOff, comp) != 0) { free(s.out); return -9; }
            if (s.outLen != uncomp || s.crc != crc) { free(s.out); return -10; }
            /* write s.out */
            char full[2048];
            snprintf(full, sizeof(full), "%s/%s", dest, clean);
            char *slash = strrchr(full, '/');
            if (slash) *slash = '\0';
            if (ow_mkdir_p(full) != 0) { free(s.out); return -11; }
            snprintf(full, sizeof(full), "%s/%s", dest, clean);
            FILE *o = ow_open_out(full);
            if (!o || (s.outLen && fwrite(s.out, 1, s.outLen, o) != s.outLen)) {
                if (o) fclose(o);
                free(s.out);
                return -12;
            }
            fclose(o);
            free(s.out);
            continue;
        } else {
            return -13; /* unsupported compression */
        }

        char full[2048];
        snprintf(full, sizeof(full), "%s/%s", dest, clean);
        char *slash = strrchr(full, '/');
        if (slash) *slash = '\0';
        if (ow_mkdir_p(full) != 0) return -11;
        snprintf(full, sizeof(full), "%s/%s", dest, clean);
        if (method == 0) {
            FILE *o = ow_open_out(full);
            if (!o || (comp && fwrite(data + dataOff, 1, comp, o) != comp)) {
                if (o) fclose(o);
                return -12;
            }
            fclose(o);
        }
    }
    if (progress) progress("done", 100);
    return 0;
}

#endif
