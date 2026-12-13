// O mínimo da CRT que o compilador pode chamar sozinho (cópias e zeragens).
#pragma once
#include <stddef.h>

#pragma function(memset)
#pragma function(memcpy)
void *memset(void *dst, int value, size_t n) {
    unsigned char *d = (unsigned char *)dst;
    while (n--) *d++ = (unsigned char)value;
    return dst;
}
void *memcpy(void *dst, const void *src, size_t n) {
    unsigned char *d = (unsigned char *)dst;
    const unsigned char *s = (const unsigned char *)src;
    while (n--) *d++ = *s++;
    return dst;
}
int _fltused = 0;
