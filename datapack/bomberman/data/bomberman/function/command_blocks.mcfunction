# Reference pour une map sans plugin.
# CB1 (0 75 0, impulse, needs redstone) : function bomberman:start
# CB2 (0 75 1, chain, conditional)    : function bomberman:give_tnt
# CB3 (0 75 2, chain, conditional)    : function bomberman:open_traps
# CB4 (0 75 3, chain)                 : title @a title {"text":"GO !","color":"green","bold":true}
#
# Le mode plugin n utilise aucun command block : les memes actions sont
# faites par BombermanSession (trappes, TNT, explosions, bonus, victoire).
