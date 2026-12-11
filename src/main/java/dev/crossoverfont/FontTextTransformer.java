
package dev.crossoverfont;

import java.util.Locale;

public final class FontTextTransformer {

    private static final String ASCII =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";

    private static final String RANKED =
        "𝘼𝘽𝘾𝘿𝙀𝙁𝙂𝙃𝙄𝙅𝙆𝙇𝙈𝙉𝙊𝙋𝙌𝙍𝙎𝙏𝙐𝙑𝙒𝙓𝙔𝙕" +
        "𝙖𝙗𝙘𝙙𝙚𝙛𝙜𝙝𝙞𝙟𝙠𝙡𝙢𝙣𝙤𝙥𝙦𝙧𝙨𝙩𝙪𝙫𝙬𝙭𝙮𝙯" +
        "𝟬𝟭𝟮𝟯𝟰𝟱𝟲𝟳𝟴𝟵";

    private static final String ROYAL =
        "𝐀𝐁𝐂𝐃𝐄𝐅𝐆𝐇𝐈𝐉𝐊𝐋𝐌𝐍𝐎𝐏𝐐𝐑𝐒𝐓𝐔𝐕𝐖𝐗𝐘𝐙" +
        "𝐚𝐛𝐜𝐝𝐞𝐟𝐠𝐡𝐢𝐣𝐤𝐥𝐦𝐧𝐨𝐩𝐪𝐫𝐬𝐭𝐮𝐯𝐰𝐱𝐲𝐳" +
        "𝟎𝟏𝟐𝟑𝟒𝟓𝟔𝟕𝟖𝟗";

    private static final String INFERNO =
        "ＡＢＣＤＥＦＧＨＩＪＫＬＭＮＯＰＱＲＳＴＵＶＷＸＹＺ" +
        "ａｂｃｄｅｆｇｈｉｊｋｌｍｎｏｐｑｒｓｔｕｖｗｘｙｚ" +
        "０１２３４５６７８９";

    private static final String FROSTBITE =
        "𝔸𝔹ℂ𝔻𝔼𝔽𝔾ℍ𝕀𝕁𝕂𝕃𝕄ℕ𝕆ℙℚℝ𝕊𝕋𝕌𝕍𝕎𝕏𝕐ℤ" +
        "𝕒𝕓𝕔𝕕𝕖𝕗𝕘𝕙𝕚𝕛𝕜𝕝𝕞𝕟𝕠𝕡𝕢𝕣𝕤𝕥𝕦𝕧𝕨𝕩𝕪𝕫" +
        "𝟘𝟙𝟚𝟛𝟜𝟝𝟞𝟟𝟠𝟡";

    private static final String GOTHIC =
        "𝔄𝔅ℭ𝔇𝔈𝔉𝔊ℌℑ𝔍𝔎𝔏𝔐𝔑𝔒𝔓𝔔ℜ𝔖𝔗𝔘𝔙𝔚𝔛𝔜ℨ" +
        "𝔞𝔟𝔠𝔡𝔢𝔣𝔤𝔥𝔦𝔧𝔨𝔩𝔪𝔫𝔬𝔭𝔮𝔯𝔰𝔱𝔲𝔳𝔴𝔵𝔶𝔷" +
        "0123456789";

    private FontTextTransformer() {}

    public static String transform(String input, FontStyle style) {
        if (input == null || input.isEmpty() || style == null
                || style == FontStyle.VANILLA) {
            return input;
        }

        if (style == FontStyle.RUNIC) {
            return toRunic(input);
        }

        if (style == FontStyle.CYBER) {
            return toCyber(input);
        }

        String target = switch (style) {
            case RANKED -> RANKED;
            case ROYAL -> ROYAL;
            case INFERNO -> INFERNO;
            case FROSTBITE -> FROSTBITE;
            case GOTHIC -> GOTHIC;
            default -> ASCII;
        };

        int[] source = ASCII.codePoints().toArray();
        int[] replacement = target.codePoints().toArray();

        if (source.length != replacement.length) {
            return input;
        }

        StringBuilder result = new StringBuilder();

        input.codePoints().forEach(cp -> {
            int index = -1;

            for (int i = 0; i < source.length; i++) {
                if (source[i] == cp) {
                    index = i;
                    break;
                }
            }

            result.appendCodePoint(
                index >= 0 ? replacement[index] : cp
            );
        });

        return result.toString();
    }

    private static String toCyber(String input) {
        String upper = input.toUpperCase(Locale.ROOT);
        StringBuilder result = new StringBuilder(">> ");

        upper.codePoints().forEach(cp -> {
            switch (cp) {
                case 'A' -> result.append('4');
                case 'E' -> result.append('3');
                case 'I' -> result.append('1');
                case 'O' -> result.append('0');
                case 'S' -> result.append('5');
                case 'T' -> result.append('7');
                case 'B' -> result.append('8');
                case 'G' -> result.append('6');
                case ' ' -> result.append('_');
                default -> result.appendCodePoint(cp);
            }
        });

        return result.append(" <<").toString();
    }

    private static String toRunic(String input) {
        String upper = input.toUpperCase(Locale.ROOT);
        StringBuilder result = new StringBuilder();

        upper.codePoints().forEach(cp ->
            result.appendCodePoint(switch (cp) {
                case 'A' -> 0x16A8;
                case 'B' -> 0x16D2;
                case 'C', 'K', 'Q' -> 0x16B2;
                case 'D' -> 0x16DE;
                case 'E' -> 0x16D6;
                case 'F' -> 0x16A0;
                case 'G' -> 0x16B7;
                case 'H' -> 0x16BA;
                case 'I' -> 0x16C1;
                case 'J', 'Y' -> 0x16C3;
                case 'L' -> 0x16DA;
                case 'M' -> 0x16D7;
                case 'N' -> 0x16BE;
                case 'O' -> 0x16DF;
                case 'P' -> 0x16C8;
                case 'R' -> 0x16B1;
                case 'S' -> 0x16CA;
                case 'T' -> 0x16CF;
                case 'U', 'V', 'W' -> 0x16A2;
                case 'X', 'Z' -> 0x16C9;
                default -> cp;
            })
        );

        return result.toString();
    }
}
