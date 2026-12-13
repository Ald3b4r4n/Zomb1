// Mapeamento do Shred Dead (classes, campos e métodos do Assembly-CSharp).
// PROVISÓRIO: preenchido a partir do dump das classes do jogo (Cpp2IL).
#pragma once

static int game_classes_ready(void) { return 1; }
static void game_init(void) { set_msg("Cheats deste jogo ainda não mapeados"); }
static int game_hooked(void) { return 0; }
static void game_tick(const Cmd *c) { (void)c; }
static void game_add_item(const char *id, int count) { (void)id; (void)count; }
static void game_action(const char *name) { (void)name; }
static char *game_write_items(char *p, char *limit) { (void)limit; return p; }
