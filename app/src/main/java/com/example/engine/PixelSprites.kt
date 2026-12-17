package com.example.engine

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.KillerType
import com.example.model.SurvivorCharacter

object PixelSprites {

    private fun buildBitmap(rows: List<String>, palette: Map<Char, Int>): ImageBitmap {
        val h = rows.size
        val w = rows.maxOf { it.length }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        for (y in 0 until h) {
            val row = rows[y]
            for (x in 0 until w) {
                val ch = if (x < row.length) row[x] else '.'
                val argb = palette[ch] ?: 0x00000000
                bmp.setPixel(x, y, argb)
            }
        }
        return bmp.asImageBitmap()
    }

    /**
     * 2D Pixel Anime Survivors (22x26) with layered hair highlights, bangs,
     * expressive 2x2 anime eyes with white glint, and shaded anime outfits.
     */
    val survivorSprites: Map<SurvivorCharacter, ImageBitmap> by lazy {
        mapOf(
            SurvivorCharacter.DWIGHT to buildBitmap(
                rows = listOf(
                    "......OOOOOOOOOO......",
                    ".....OHHHHHHHHHHO.....",
                    "....OHHLLLLHHHHHHO....",
                    "...OHHLLHHHHHHHHHHO...",
                    "...OHHHSSSSSSSSSHHO...",
                    "...OHHSSGGGGGGSSSHO...",
                    "...OHSSGWESSSEWGSSO...",
                    "...OHSSGBISSSIBGSSO...",
                    "....OSSGGGGGGGGGSO....",
                    ".....OSSSSSSSSSSO.....",
                    "......OOSSSSSSOO......",
                    "....OOOOWWRRWWOOOO....",
                    "...OJJJJWWRRWWJJJJO...",
                    "...OJDDJWWTTWWJDDJO...",
                    "..OSJDDJJJTTJJJDDJSO..",
                    "..OSSJJJJJTTJJJJJSSO..",
                    "...OOJJJJJJJJJJJJOO...",
                    "....OJJJJDDDDJJJJO....",
                    "....OPPPPPPPPPPPPO....",
                    "....OPPPPO..OPPPPO....",
                    "....OPPPPO..OPPPPO....",
                    "....OPPPPO..OPPPPO....",
                    "....OKKKKO..OKKKKO....",
                    "....OKKKKO..OKKKKO....",
                    "....OOOOOO..OOOOOO...."
                ),
                palette = mapOf(
                    'O' to 0xFF0A0B10.toInt(),
                    'H' to 0xFF33231D.toInt(),
                    'L' to 0xFF6B4E42.toInt(),
                    'S' to 0xFFF2C8AC.toInt(),
                    'W' to 0xFFF7F8FC.toInt(),
                    'E' to 0xFF1F2A3C.toInt(),
                    'B' to 0xFF4C6894.toInt(),
                    'I' to 0xFFFFFFFF.toInt(),
                    'G' to 0xFF8CA0B8.toInt(),
                    'R' to 0xFFD91E36.toInt(),
                    'T' to 0xFF9E1728.toInt(),
                    'J' to 0xFFCBD4E0.toInt(),
                    'D' to 0xFF7B8596.toInt(),
                    'P' to 0xFF232B3B.toInt(),
                    'K' to 0xFF1A161A.toInt()
                )
            ),
            SurvivorCharacter.MEG to buildBitmap(
                rows = listOf(
                    "....OOOOO....OOOOO....",
                    "...OHHHHHO..OHHHHHO...",
                    "..OHHHLLHO..OHLLHHHO..",
                    "..OHHHOHHHHHHHHHOHHHO.",
                    "..OHHHOHHLLLLHHHOHHHO.",
                    "...OOOHHHSSSSSHHHOOO..",
                    "....OHHSSSSSSSSSHHO...",
                    "....OHSSWESSSEWSSHO...",
                    "....OHSSBIsssIBSSHO...",
                    ".....OSSSSSSSSSSSO....",
                    "......OOSSSSSSSOO.....",
                    "....OOOJJJJJJJJJOOO...",
                    "...OJJJJJWWWWWJJJJJO..",
                    "..OJJDDDWWWWWWWDDDJO..",
                    "..OSJDDJJJWWWJJJDDJSO.",
                    "..OSSJJJJJJJJJJJJJSSO.",
                    "...OOJJJJDDDDDJJJJOO..",
                    "....OJJJJDDDDDJJJJO...",
                    "....OPPPPPPPPPPPPPO...",
                    "....OPPPPO...OPPPPO...",
                    "....OPPPPO...OPPPPO...",
                    "....OPPPPO...OPPPPO...",
                    "....OKKKKO...OKKKKO...",
                    "....OWWWWO...OWWWWO...",
                    "....OOOOOO...OOOOOO..."
                ),
                palette = mapOf(
                    'O' to 0xFF0A0B10.toInt(),
                    'H' to 0xFFA63D2A.toInt(),
                    'L' to 0xFFE37854.toInt(),
                    'S' to 0xFFF4CEB4.toInt(),
                    's' to 0xFFE5AE8E.toInt(),
                    'W' to 0xFFF5F7FA.toInt(),
                    'E' to 0xFF286058.toInt(),
                    'B' to 0xFF429E8F.toInt(),
                    'I' to 0xFFFFFFFF.toInt(),
                    'J' to 0xFFC73244.toInt(),
                    'D' to 0xFF8A1D2C.toInt(),
                    'P' to 0xFF222733.toInt(),
                    'K' to 0xFF1A161A.toInt()
                )
            ),
            SurvivorCharacter.CLAUDETTE to buildBitmap(
                rows = listOf(
                    ".....OOOOOOOOOOOO.....",
                    "...OOHHHHHHHHHHHHOO...",
                    "..OHHHLLHHHHHHLLHHHO..",
                    ".OHHHHHHHHHHHHHHHHHHO.",
                    ".OHHHSSSSSSSSSSSSHHHO.",
                    ".OHHSSGGGGGGGGGGSSSHO.",
                    ".OHSSGWESSGGSSEWGSSHO.",
                    ".OHSSGBISSSSSSIBGSSHO.",
                    "..OSSSSSSssssSSSSSSO..",
                    "...OOSSSSSSSSSSSSOO...",
                    ".....OOOSSSSSSOOO.....",
                    "...OOOOJJJJJJJJOOOO...",
                    "..OJJJJJTTTTTTJJJJJO..",
                    "..OJJDDJTTTTTTJDDJJO..",
                    ".OSSJDDJJJJJJJJDDJSSO.",
                    ".OSSJJJJJJJJJJJJJJSSO.",
                    "..OOJJJDDDDDDDDJJJOO..",
                    "...OJJJDDDDDDDDJJJO...",
                    "...OPPPPPPPPPPPPPPO...",
                    "...OPPPPO....OPPPPO...",
                    "...OPPPPO....OPPPPO...",
                    "...OPPPPO....OPPPPO...",
                    "...OKKKKO....OKKKKO...",
                    "...OKKKKO....OKKKKO...",
                    "...OOOOOO....OOOOOO..."
                ),
                palette = mapOf(
                    'O' to 0xFF0A0B10.toInt(),
                    'H' to 0xFF241B29.toInt(),
                    'L' to 0xFF543F61.toInt(),
                    'S' to 0xFFC99072.toInt(),
                    's' to 0xFFB07256.toInt(),
                    'G' to 0xFF96A4B8.toInt(),
                    'W' to 0xFFF7F8FC.toInt(),
                    'E' to 0xFF3E2B24.toInt(),
                    'B' to 0xFF7D553D.toInt(),
                    'I' to 0xFFFFFFFF.toInt(),
                    'J' to 0xFF7A528C.toInt(),
                    'D' to 0xFF4F325C.toInt(),
                    'T' to 0xFF45A894.toInt(),
                    'P' to 0xFF2A2E3B.toInt(),
                    'K' to 0xFF1A161A.toInt()
                )
            ),
            SurvivorCharacter.JAKE to buildBitmap(
                rows = listOf(
                    ".....OOOOOOOOOOOO.....",
                    "...OOHHHHHHHHHHHHOO...",
                    "..OHHHLLHHHHHHHHHHHO..",
                    "..OHHHHHHHHHLLHHHHHO..",
                    "...OHHHSSSSSSSSSHHO...",
                    "...OHHSSSSSSSSSSSHO...",
                    "...OHSSWESSSSSEWSSHO..",
                    "...OHSSBIsSSSsIBSSHO..",
                    "....OSSSSSSSSSSSSSO...",
                    ".....OOSSSSSSSSSOO....",
                    ".....OOTTTTTTTTTOO....",
                    "...OOOJJTTTTTTTTJJOOO.",
                    "..OJJJJJTTTTTTTTJJJJO.",
                    "..OJJDDJJJJJJJJJJDDJO.",
                    ".OSSJDDJJJJJJJJJJDDJSO",
                    ".OSSJJJJJJJJJJJJJJJSSO",
                    "..OOJJJDDDDDDDDDDJJOO.",
                    "...OJJJDDDDDDDDDDJJO..",
                    "...OPPPPPPPPPPPPPPPO..",
                    "...OPPPPO....OPPPPO...",
                    "...OPPPPO....OPPPPO...",
                    "...OPPPPO....OPPPPO...",
                    "...OKKKKO....OKKKKO...",
                    "...OKKKKO....OKKKKO...",
                    "...OOOOOO....OOOOOO..."
                ),
                palette = mapOf(
                    'O' to 0xFF0A0B10.toInt(),
                    'H' to 0xFF1A1D29.toInt(),
                    'L' to 0xFF424C6B.toInt(),
                    'S' to 0xFFEBC0A2.toInt(),
                    's' to 0xFFD49D7E.toInt(),
                    'W' to 0xFFF5F7FA.toInt(),
                    'E' to 0xFF242B38.toInt(),
                    'B' to 0xFF4B5C78.toInt(),
                    'I' to 0xFFFFFFFF.toInt(),
                    'T' to 0xFF8C3B32.toInt(),
                    'J' to 0xFF4A694D.toInt(),
                    'D' to 0xFF2D4530.toInt(),
                    'P' to 0xFF22252E.toInt(),
                    'K' to 0xFF1A161A.toInt()
                )
            )
        )
    }

    /**
     * 2D Pixel Anime Killers (26x30) with dramatic silhouettes, glowing anime eyes,
     * detailed masks, flowing coats, and gleaming weapons.
     */
    val killerSprites: Map<KillerType, ImageBitmap> by lazy {
        mapOf(
            KillerType.TRAPPER to buildBitmap(
                rows = listOf(
                    "......OOOOOOOOOOOO......",
                    "....OOHHHHHHHHHHHHOO....",
                    "...OHHHMMMMMMMMMMHHHO...",
                    "...OHHMMMMMMMMMMMMHHO...",
                    "...OHHMMMDDMMDDMMMHHO...",
                    "...OHHMMRREMMERRMMHHO...",
                    "...OHHMMRRMMMMRRMMHHO...",
                    "....OMMMTTTTTTTTMMMO....",
                    "....OMMMTWWTTWWTMMMO....",
                    ".....OOMMMMMMMMMMOO.....",
                    "...OOOOCCCCCCCCCCOOOO...",
                    "..OCCCCCRRRRRRRRCCCCCO..",
                    "..OCCDDCRRRRRRRRCDDCCO..",
                    ".OSSCCDDCCCCCCCCDDCCSSO.",
                    ".OSSCCCCCCCCCCCCCCCCSSO.",
                    "..OOCCDDDDDDDDDDDDCCOO..",
                    "..OCCCCDDDDDDDDDDCCCCOW.",
                    "..OCCCPPPPPPPPPPPPCCOWW.",
                    "...OOOPPPPPPPPPPPPOOWWW.",
                    "....OPPPPPPPPPPPPPOOWRW.",
                    "....OPPPPPO..OPPPPOOWRW.",
                    "....OPPPPPO..OPPPPOOWWW.",
                    "....OPPPPPO..OPPPPO.OOO.",
                    "....OBBBBBO..OBBBBO.....",
                    "....OBBBBBO..OBBBBO.....",
                    "....OOOOOOO..OOOOOO....."
                ),
                palette = mapOf(
                    'O' to 0xFF07080C.toInt(),
                    'H' to 0xFF231D21.toInt(), // dark hair peeking past mask
                    'M' to 0xFFE6DDD1.toInt(), // porcelain oni-skull mask
                    'D' to 0xFF3E3533.toInt(), // mask shadow / straps
                    'R' to 0xFFFF243B.toInt(), // glowing crimson eyes & blood
                    'E' to 0xFFFFFFFF.toInt(), // eye pinpoint glint
                    'T' to 0xFF261E1E.toInt(), // mask grin slit
                    'W' to 0xFFD9E1EB.toInt(), // teeth & steel cleaver
                    'C' to 0xFF473E3A.toInt(), // rugged coat
                    'S' to 0xFFA67E6B.toInt(), // scarred hands
                    'P' to 0xFF22252E.toInt(),
                    'B' to 0xFF161315.toInt()
                )
            ),
            KillerType.WRAITH to buildBitmap(
                rows = listOf(
                    "......OOOOOOOOOOOO......",
                    "....OOHHHHHHHHHHHHOO....",
                    "...OHHDDDDDDDDDDDDHHO...",
                    "..OHHDDDDLLLLLLDDDDHHO..",
                    "..OHHDDDSSSSSSSSDDDHHO..",
                    "..OHHDDSSWWSSWWSSDDHHO..",
                    "..OHHDDSSIISSIISSDDHHO..",
                    "...OHDDDDDDDDDDDDDDHO...",
                    "....OODDDDDDDDDDDDOO....",
                    "...OOOORRRRRRRRRROOOO...",
                    "..ORRRRRGGGGGGGGRRRRRO..",
                    ".ORRRRGGGGGGGGGGGGRRRRO.",
                    ".ORRRRRGGGGGGGGGGGRRRRO.",
                    ".OBBRRRRRGGGGGGGRRRRRRO.",
                    "OBYYBRRRRRRRRRRRRRRRRRO.",
                    "OBYYBRRRRRDDDDDRRRRRRO..",
                    ".OBBRRRRRRDDDDDRRRRRO...",
                    "..OORRRRRRDDDDDRRRROO...",
                    "...ORRRRRRRRRRRRRRRO....",
                    "...ORRRRRRO..ORRRRRO....",
                    "...ORRRROO....OORRRO....",
                    "...ORROO........OORRO...",
                    "...ORRO..........ORRO...",
                    "...OOO............OOO..."
                ),
                palette = mapOf(
                    'O' to 0xFF06070B.toInt(),
                    'H' to 0xFF6B778F.toInt(), // spectral silver-blue anime hair wisps
                    'L' to 0xFFB0BCD4.toInt(), // ghostly crown shine
                    'D' to 0xFF1E222E.toInt(), // shrouded hood
                    'S' to 0xFF2C3140.toInt(), // bandaged face
                    'W' to 0xFF7AF5FF.toInt(), // cyan phantom eye glow
                    'I' to 0xFFFFFFFF.toInt(), // bright eye core
                    'R' to 0xFF33394A.toInt(), // tattered cloak
                    'G' to 0xFF7C879E.toInt(), // rib markings
                    'B' to 0xFF9C7228.toInt(), // wailing bell rim
                    'Y' to 0xFFF2C15A.toInt()  // golden wailing bell
                )
            ),
            KillerType.HUNTRESS to buildBitmap(
                rows = listOf(
                    "....OOO..........OOO....",
                    "...OAAAO........OAAAO...",
                    "...OAAAO........OAAAO...",
                    "...OAWAO........OAWAO...",
                    "...OAAAO.OOOOOO.OAAAO...",
                    "...OHHHMMMMMMMMMMHHHO...",
                    "..OHHHMMMMMMMMMMMMHHHO..",
                    "..OHHMMMDDMMMMDDMMMHHO..",
                    "..OHHMMMRREMMERRMMMHHO..",
                    "...OHHMMMMMMMMMMMMHHO...",
                    "...OHHHMMMRRRRMMMHHO....",
                    "....OOHHHHHHHHHHHHOO....",
                    "..OOOOGGGGGGGGGGGGOOOO..",
                    ".OFFFFFFRRRRRRRRFFFFFFO.",
                    ".OGGGGGGRRRRRRRRGGGGGGO.",
                    ".OGGDDGGGGGGGGGGGGDDGGO.",
                    ".OSSGGGGGGGGGGGGGGGGSSO.",
                    "..OOGGGGGDDDDDDGGGGGOO..",
                    "..OGGGGGDDDDDDDDGGGGGOH.",
                    "...OGGGPPPPPPPPPPGGGOHH.",
                    "...OGGGPPPPPPPPPPGGGOHW.",
                    "....OPPPPPPOOPPPPPPO.OW.",
                    "....OPPPPPPOOPPPPPPO.OO.",
                    "....OBBBBBBOOBBBBBBO....",
                    "....OBBBBBBOOBBBBBBO....",
                    "....OOOOOO..OOOOOO......"
                ),
                palette = mapOf(
                    'O' to 0xFF07080C.toInt(),
                    'A' to 0xFFD9D0C3.toInt(), // rabbit ears
                    'W' to 0xFFF7F2EA.toInt(), // inner ear / axe edge
                    'H' to 0xFF5C4236.toInt(), // braided hair
                    'M' to 0xFFF2EAE0.toInt(), // anime rabbit mask
                    'D' to 0xFF362E32.toInt(), // mask brow shadow
                    'R' to 0xFFD91E36.toInt(), // crimson eyes & blood apron
                    'E' to 0xFFFFFFFF.toInt(),
                    'F' to 0xFF8C7E70.toInt(), // fur trim collar
                    'G' to 0xFF385443.toInt(), // hunter forest coat
                    'S' to 0xFFE0B89E.toInt(),
                    'P' to 0xFF2B2420.toInt(),
                    'B' to 0xFF1A1412.toInt()
                )
            )
        )
    }

    /**
     * Creepy Dead Pine / Gnarled Horror Tree sprite (20x26) for Haunted Forest obstacles
     */
    val hauntedTree: ImageBitmap by lazy {
        buildBitmap(
            rows = listOf(
                "........OOOO........",
                "......OOGGGGOO......",
                ".....OGGGGGGGGO.....",
                "....OGGDDDDDDGGO....",
                "...OOGGDDDDDDGGOO...",
                "..OGGGGGDDDDGGGGGO..",
                ".OGGDDDDDDDDDDDDGGO.",
                ".OOGDDDDDDDDDDDDGOO.",
                "...OOOGGTTTTGGOOO...",
                "..O..OGGTTTGGGO..O..",
                ".OBO..OOTTTTOO..OBO.",
                "..OBBO.OTTTTO.OBBO..",
                "...OBBOOTTTTOOBBO...",
                ".....OOOTTTTOOO.....",
                ".......OTTTTO.......",
                ".......OTDDTO.......",
                ".......OTTTTO.......",
                "......OOTDDTOO......",
                ".....OTTTTDDTTO.....",
                "....OTTTDDDDTTTO....",
                "...OOTTDDDDDDTTOO...",
                "...OOOOOOOOOOOOOO..."
            ),
            palette = mapOf(
                'O' to 0xFF06080B.toInt(),
                'G' to 0xFF1B332A.toInt(), // eerie midnight pine needles
                'D' to 0xFF0E1C17.toInt(), // deep forest shadow
                'T' to 0xFF3D2A24.toInt(), // gnarled bark
                'B' to 0xFF291B17.toInt()  // twisted dead branches
            )
        )
    }

    /**
     * Mossy Tombstone / Ruined Forest Shrine (16x16) for LOW_OBSTACLE cover
     */
    val mossyTombstone: ImageBitmap by lazy {
        buildBitmap(
            rows = listOf(
                "....OOOOOOOO....",
                "...OSSSSSSSSO...",
                "..OSSLLLLLLSSO..",
                "..OSSDDDDDDSSO..",
                "..OSSDSSSSSDDO..",
                "..OSSDDSSSDDDO..",
                "..OSSDDDDDDSSO..",
                "..OGGSSSSSSGGO..",
                "..OGGGSSSSGGGO..",
                ".OOGGGGGGGGGGOO.",
                ".OSSSSSSSSSSSSO.",
                ".ODDDDDDDDDDDDO.",
                ".OOOOOOOOOOOOOO."
            ),
            palette = mapOf(
                'O' to 0xFF080A0E.toInt(),
                'S' to 0xFF4F5666.toInt(),
                'L' to 0xFF727C91.toInt(),
                'D' to 0xFF2C313D.toInt(),
                'G' to 0xFF2B4A38.toInt() // creeping moss
            )
        )
    }

    val generatorUnpowered: ImageBitmap by lazy {
        buildBitmap(
            rows = listOf(
                ".......OO.......",
                "......OCCO......",
                "......OCCO......",
                "......OCCO......",
                "..OOOOOOOOOOOO..",
                ".OMMMMMMMMMMMMO.",
                ".OMYYMMRRMMYYMO.",
                ".OMMMMMMMMMMMMO.",
                ".OMDDMMMMMMDDMO.",
                ".OMDDMMMMMMDDMO.",
                ".OMMMMMMMMMMMMO.",
                "..OOOOOOOOOOOO..",
                "..OO........OO.."
            ),
            palette = mapOf(
                'O' to 0xFF090B0F.toInt(),
                'C' to 0xFF5A6375.toInt(),
                'M' to 0xFF434A59.toInt(),
                'D' to 0xFF272C36.toInt(),
                'Y' to 0xFF805D1B.toInt(),
                'R' to 0xFF7D222B.toInt()
            )
        )
    }

    val generatorPowered: ImageBitmap by lazy {
        buildBitmap(
            rows = listOf(
                "......OOOO......",
                ".....OYYYYO.....",
                "......OCCO......",
                "......OCCO......",
                "..OOOOOOOOOOOO..",
                ".OMMMMMMMMMMMMO.",
                ".OMYYMMGGMMYYMO.",
                ".OMMMMMMMMMMMMO.",
                ".OMYYMMMMMMYYMO.",
                ".OMDDMMMMMMDDMO.",
                ".OMMMMMMMMMMMMO.",
                "..OOOOOOOOOOOO..",
                "..OO........OO.."
            ),
            palette = mapOf(
                'O' to 0xFF090B0F.toInt(),
                'C' to 0xFF7A869E.toInt(),
                'M' to 0xFF545E73.toInt(),
                'D' to 0xFF2F3645.toInt(),
                'Y' to 0xFFFFC145.toInt(),
                'G' to 0xFF43E888.toInt()
            )
        )
    }

    val hookEmpty: ImageBitmap by lazy {
        buildBitmap(
            rows = listOf(
                "......OOOO......",
                ".....ORRRRO.....",
                ".....OR..OO.....",
                ".....OR.........",
                "....OOI.........",
                "...OIIO.........",
                "...OIOO.........",
                "....OO..........",
                ".....OR.........",
                ".....OR.........",
                ".....OR.........",
                "....OSSO........",
                "...OSSSSO......."
            ),
            palette = mapOf(
                'O' to 0xFF0A0B0F.toInt(),
                'R' to 0xFF6B3E2E.toInt(),
                'I' to 0xFFB0BAC9.toInt(),
                'S' to 0xFF3A3F4A.toInt()
            )
        )
    }

    val hookOccupied: ImageBitmap by lazy {
        buildBitmap(
            rows = listOf(
                "...OO.OOOO.OO...",
                "..OCROORRRORCO..",
                "...OCRO..ORCO...",
                "....OR..........",
                "...OOI..........",
                "..OIIO..........",
                "..OCCO..........",
                "...OO...........",
                "....OR..........",
                "...OCRO.........",
                "..OC.OR.........",
                "....OSSO........",
                "...OSSSSO......."
            ),
            palette = mapOf(
                'O' to 0xFF0A0B0F.toInt(),
                'R' to 0xFF6B3E2E.toInt(),
                'I' to 0xFFD91E36.toInt(),
                'C' to 0xFFFF3B54.toInt(),
                'S' to 0xFF3A3F4A.toInt()
            )
        )
    }

    val chestClosed: ImageBitmap by lazy {
        buildBitmap(
            rows = listOf(
                "..OOOOOOOOOO..",
                ".OWWWWWWWWWWO.",
                ".OWWYYYYYYWWO.",
                ".OWWWWWWWWWWO.",
                ".OOOOOOOOOOOO.",
                ".OWWWYYYYWWWO.",
                ".OWWWWWWWWWWO.",
                ".OWWWWWWWWWWO.",
                "..OOOOOOOOOO.."
            ),
            palette = mapOf(
                'O' to 0xFF090B0F.toInt(),
                'W' to 0xFF6E472B.toInt(),
                'Y' to 0xFFD9A441.toInt()
            )
        )
    }

    val chestOpen: ImageBitmap by lazy {
        buildBitmap(
            rows = listOf(
                "..OOOOOOOOOO..",
                ".ODDDDDDDDDDO.",
                ".ODDDDDDDDDDO.",
                ".OOOOOOOOOOOO.",
                ".OWWWWWWWWWWO.",
                ".OWWWYYYYWWWO.",
                ".OWWWWWWWWWWO.",
                "..OOOOOOOOOO.."
            ),
            palette = mapOf(
                'O' to 0xFF090B0F.toInt(),
                'W' to 0xFF5A3921.toInt(),
                'D' to 0xFF1D1B22.toInt(),
                'Y' to 0xFF8A6B2E.toInt()
            )
        )
    }

    val bearTrapArmed: ImageBitmap by lazy {
        buildBitmap(
            rows = listOf(
                "...O......O...",
                "..OIO....OIO..",
                ".OIIOOOOOOIIO.",
                ".OI..ORRO..IO.",
                ".OIIOOOOOOIIO.",
                "..OIO....OIO..",
                "...O......O..."
            ),
            palette = mapOf(
                'O' to 0xFF090B0F.toInt(),
                'I' to 0xFF8D96A6.toInt(),
                'R' to 0xFF991A28.toInt()
            )
        )
    }

    val hatchClosed: ImageBitmap by lazy {
        buildBitmap(
            rows = listOf(
                "OOOOOOOOOOOO",
                "OMMMMMMMMMMO",
                "OMDDDDDDDDMO",
                "OMDDDDDDDDMO",
                "OMDDDDDDDDMO",
                "OMMMYYYYMMMO",
                "OOOOOOOOOOOO"
            ),
            palette = mapOf(
                'O' to 0xFF090B0F.toInt(),
                'M' to 0xFF5A6375.toInt(),
                'D' to 0xFF2B313D.toInt(),
                'Y' to 0xFF9C7932.toInt()
            )
        )
    }

    val hatchOpen: ImageBitmap by lazy {
        buildBitmap(
            rows = listOf(
                "OOOOOOOOOOOO",
                "OMMMMMMMMMMO",
                "OMAAAAAAAAAO",
                "OMAAAAAAAAAO",
                "OMAAAAAAAAAO",
                "OMMMMMMMMMMO",
                "OOOOOOOOOOOO"
            ),
            palette = mapOf(
                'O' to 0xFF090B0F.toInt(),
                'M' to 0xFF8593AD.toInt(),
                'A' to 0xFF040508.toInt()
            )
        )
    }
}
