# A appeler depuis le bouton START du lobby.
title @a title {"text":"BOMBERMAN","color":"red","bold":true}
title @a subtitle {"text":"La trappe s ouvre !","color":"gray"}
playsound minecraft:block.iron_trapdoor.open master @a ~ ~ ~ 1 0.8
give @a minecraft:tnt 16
effect give @a minecraft:resistance 2 4 true
fill -10 79 -10 -8 79 -8 oak_trapdoor[half=bottom,facing=north,open=true]
fill -6 79 -10 -4 79 -8 oak_trapdoor[half=bottom,facing=north,open=true]
fill 8 79 -10 10 79 -8 oak_trapdoor[half=bottom,facing=north,open=true]
fill 4 79 -10 6 79 -8 oak_trapdoor[half=bottom,facing=north,open=true]
fill -10 79 7 -8 79 9 oak_trapdoor[half=bottom,facing=north,open=true]
fill -6 79 7 -4 79 9 oak_trapdoor[half=bottom,facing=north,open=true]
fill 8 79 7 10 79 9 oak_trapdoor[half=bottom,facing=north,open=true]
fill 4 79 7 6 79 9 oak_trapdoor[half=bottom,facing=north,open=true]
schedule function bomberman:begin 2s
