/* Shared footer parser for the self-contained OpenWorld! executable. */
#ifndef OW_PAYLOAD_H
#define OW_PAYLOAD_H
#include <stdint.h>
#include <stddef.h>
#include <string.h>

#define OW_FOOTER_MAGIC "OWSELF01"
#define OW_FOOTER_END   "OWEND001"
#define OW_FOOTER_SIZE  24

typedef struct { uint64_t offset, size; } PayloadInfo;

static inline int ow_parse_footer(const uint8_t *footer, uint64_t fileSize, PayloadInfo *info) {
    if (fileSize < OW_FOOTER_SIZE + 1024) return 0;
    if (memcmp(footer, OW_FOOTER_MAGIC, 8) != 0 || memcmp(footer + 16, OW_FOOTER_END, 8) != 0)
        return 0;
    uint64_t sz = 0;
    for (int i = 0; i < 8; i++) sz |= (uint64_t)footer[8 + i] << (8 * i);
    if (sz > fileSize - OW_FOOTER_SIZE) return 0;
    info->size = sz;
    info->offset = (fileSize - OW_FOOTER_SIZE) - sz;
    return 1;
}
#endif
