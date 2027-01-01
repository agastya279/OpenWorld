#include "inflate.h"
#include <stdio.h>
#include <stdlib.h>

int main(int argc, char **argv) {
    if (argc != 3) return 2;
    FILE *f = fopen(argv[1], "rb");
    if (!f) return 3;
    fseek(f, 0, SEEK_END);
    long n = ftell(f);
    fseek(f, 0, SEEK_SET);
    uint8_t *buf = (uint8_t *)malloc((size_t)n);
    if (fread(buf, 1, (size_t)n, f) != (size_t)n) return 4;
    fclose(f);
    OwInflate s;
    if (ow_inflate_raw(&s, buf, (size_t)n) != 0) { fprintf(stderr, "inflate failed\n"); return 5; }
    FILE *o = fopen(argv[2], "wb");
    fwrite(s.out, 1, s.outLen, o);
    fclose(o);
    printf("inflated %zu bytes crc=%08x\n", s.outLen, s.crc);
    free(s.out); free(buf);
    return 0;
}
