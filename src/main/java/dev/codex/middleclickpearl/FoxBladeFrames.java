package dev.codex.middleclickpearl;

final class FoxBladeFrames {
    private static final FoxBladeMotion.Track IDLE_R = new FoxBladeMotion.Track(FoxBladeMotion.r(0));
    private static final FoxBladeMotion.Track IDLE_L = new FoxBladeMotion.Track(FoxBladeMotion.l(0));
    private static final FoxBladeMotion.Track DRAW_R = new FoxBladeMotion.Track(FoxBladeMotion.k(0, 292, 249, 76, 415, 289, 111, 125, 65, 40), FoxBladeMotion.k(2, 278, 218, 77, 391, 233, 116, 147, 62, 42), FoxBladeMotion.k(4, 269, 151, 78, 372, 133, 131, 170, 56, 43), FoxBladeMotion.k(5, 253, 144, 77, 351, 113, 133, 158, 50, 44), FoxBladeMotion.g(6, 248, 135, 78, 275, 105, 154, 122, 48, 45, 247, 142), FoxBladeMotion.g(7, 235, 132, 74, 162, 119, 132, 68, 48, 43, 233, 143), FoxBladeMotion.g(8, 225, 127, 72, 136, 140, 136, 30, 49, 42, 236, 142), FoxBladeMotion.g(9, 220, 126, 74, 84, 209, 104, 2, 49, 43, 231, 140), FoxBladeMotion.g(10, 219, 121, 77, 195, 251, 82, -49, 50, 44, 219, 143), FoxBladeMotion.g(11, 217, 123, 77, 244, 251, 86, -86, 50, 43, 220, 144), FoxBladeMotion.g(12, 215, 126, 78, 341, 190, 94, -132, 49, 43, 218, 133), FoxBladeMotion.g(14, 219, 126, 83, 343, 170, 101, -206, 47, 42, 222, 132), FoxBladeMotion.k(16, 217, 147, 82, 331, 162, 123, -211, 45, 41), FoxBladeMotion.k(18, 191, 156, 81, 285, 152, 133, -209, 35, 39), FoxBladeMotion.k(21, 165, 139, 84, 252, 124, 136, -208, 31, 40), FoxBladeMotion.k(24, 151, 125, 86, 232, 110, 137, -208, 29, 40), FoxBladeMotion.k(35, 151, 125, 86, 232, 110, 137, -208, 29, 40));
    private static final FoxBladeMotion.Track DRAW_L = new FoxBladeMotion.Track(FoxBladeMotion.k(0, -57, 257, 63, -191, 302, 83, 47, 133, 41), FoxBladeMotion.k(5, -38, 232, 66, -165, 284, 91, 46, 137, 40), FoxBladeMotion.k(8, -8, 183, 69, -125, 289, 82, 42, 143, 41), FoxBladeMotion.g(9, 32, 137, 65, -120, 242, 76, 39, 142, 44, 36, 164), FoxBladeMotion.g(10, 52, 119, 63, -86, 241, 72, 34, 141, 46, 75, 145), FoxBladeMotion.g(12, 71, 109, 64, -58, 237, 72, -12, 140, 46, 94, 130), FoxBladeMotion.g(14, 86, 105, 62, -46, 231, 70, -33, 141, 44, 103, 125), FoxBladeMotion.g(16, 95, 114, 67, -22, 233, 74, 4, 141, 43, 113, 123), FoxBladeMotion.g(17, 100, 119, 67, -31, 221, 77, 17, 142, 44, 116, 125), FoxBladeMotion.g(18, 105, 127, 67, -31, 195, 75, 33, 144, 45, 117, 131), FoxBladeMotion.k(20, 115, 148, 70, -12, 188, 97, 44, 140, 44), FoxBladeMotion.k(23, 143, 157, 64, 6, 190, 83, 51, 130, 44), FoxBladeMotion.l(26), FoxBladeMotion.l(35));
    private static final FoxBladeMotion.Track REDRAW_R = new FoxBladeMotion.Track(FoxBladeMotion.k(0, 297, 153, 74, 375, 199, 111, 143, 49, 42), FoxBladeMotion.k(1, 276, 141, 75, 348, 168, 135, 153, 46, 42), FoxBladeMotion.k(2, 252, 129, 77, 329, 98, 137, 170, 49, 43), FoxBladeMotion.g(3, 239, 121, 78, 208, 106, 164, 128, 49, 44, 240, 132), FoxBladeMotion.g(4, 236, 125, 76, 152, 124, 125, 69, 48, 43, 234, 134), FoxBladeMotion.g(5, 235, 125, 75, 128, 140, 113, 37, 47, 43, 234, 137), FoxBladeMotion.g(6, 235, 125, 76, 148, 188, 107, 14, 47, 44, 234, 137), FoxBladeMotion.g(7, 227, 124, 77, 222, 236, 98, -35, 48, 44, 226, 140), FoxBladeMotion.g(8, 223, 121, 76, 326, 202, 102, -101, 47, 44, 225, 136), FoxBladeMotion.g(9, 222, 122, 78, 348, 143, 99, -153, 48, 43, 222, 129), FoxBladeMotion.k(12, 215, 134, 80, 355, 141, 97, -187, 43, 42), FoxBladeMotion.k(14, 194, 148, 79, 295, 160, 127, -201, 32, 41), FoxBladeMotion.k(16, 179, 148, 81, 265, 145, 132, -207, 33, 40), FoxBladeMotion.k(18, 162, 136, 84, 241, 117, 135, -208, 31, 40), FoxBladeMotion.r(20), FoxBladeMotion.r(35));
    private static final FoxBladeMotion.Track REDRAW_L = new FoxBladeMotion.Track(FoxBladeMotion.k(0, -60, 254, 67, -186, 290, 86, 47, 135, 42), FoxBladeMotion.k(7, -58, 232, 66, -188, 266, 86, 48, 139, 43), FoxBladeMotion.k(9, 40, 172, 70, -49, 103, 106, 108, 140, 43), FoxBladeMotion.k(10, 71, 151, 70, -22, 101, 114, 140, 139, 43), FoxBladeMotion.g(11, 73, 151, 72, -25, 101, 116, 146, 138, 44, 75, 150), FoxBladeMotion.g(12, 81, 139, 75, 221, 171, 90, 182, 130, 44, 79, 146), FoxBladeMotion.g(13, 83, 136, 74, 175, 203, 107, 142, 128, 45, 82, 147), FoxBladeMotion.g(14, 89, 129, 71, 83, 256, 83, 108, 130, 43, 86, 151), FoxBladeMotion.g(15, 94, 133, 69, -14, 234, 92, 77, 130, 43, 92, 150), FoxBladeMotion.g(16, 104, 139, 68, 6, 210, 100, 58, 134, 43, 109, 146), FoxBladeMotion.k(17, 109, 142, 68, 14, 185, 112, 48, 134, 44), FoxBladeMotion.k(18, 143, 155, 63, -8, 185, 78, 50, 127, 44), FoxBladeMotion.l(20), FoxBladeMotion.l(35));
    private static final FoxBladeMotion.Track SHEATHE_R = new FoxBladeMotion.Track(FoxBladeMotion.r(0), FoxBladeMotion.k(4, 157, 136, 79, 237, 133, 139, 146, 32, 43), FoxBladeMotion.k(8, 180, 159, 72, 249, 185, 145, 120, 36, 47), FoxBladeMotion.k(12, 218, 198, 68, 303, 247, 123, 85, 47, 47), FoxBladeMotion.k(16, 249, 246, 73, 326, 302, 125, 76, 50, 43));
    private static final FoxBladeMotion.Track SHEATHE_L = new FoxBladeMotion.Track(FoxBladeMotion.l(0), FoxBladeMotion.k(3, 154, 169, 59, 28, 197, 90, 58, 123, 44), FoxBladeMotion.k(7, 132, 184, 61, 32, 237, 102, 71, 121, 46), FoxBladeMotion.k(11, 93, 210, 65, 2, 273, 113, 94, 128, 44), FoxBladeMotion.k(16, 65, 250, 69, -21, 307, 119, 102, 132, 41));

    static FoxBladeMotion.Track clip(FoxBladeMotion.Clip c, boolean right) {
        return switch (c) {
            default -> throw new MatchException(null, null);
            case FoxBladeMotion.Clip.IDLE -> {
                if (right) {
                    yield IDLE_R;
                }
                yield IDLE_L;
            }
            case FoxBladeMotion.Clip.DRAW -> {
                if (right) {
                    yield DRAW_R;
                }
                yield DRAW_L;
            }
            case FoxBladeMotion.Clip.REDRAW -> {
                if (right) {
                    yield REDRAW_R;
                }
                yield REDRAW_L;
            }
            case FoxBladeMotion.Clip.INSPECT -> {
                if (right) {
                    yield FoxBladeInspectFrames.R;
                }
                yield FoxBladeInspectFrames.L;
            }
            case FoxBladeMotion.Clip.SLASH_RIGHT -> {
                if (right) {
                    yield FoxBladeAttackFrames.RIGHT_R;
                }
                yield FoxBladeAttackFrames.RIGHT_L;
            }
            case FoxBladeMotion.Clip.SLASH_LEFT -> {
                if (right) {
                    yield FoxBladeAttackFrames.LEFT_R;
                }
                yield FoxBladeAttackFrames.LEFT_L;
            }
            case FoxBladeMotion.Clip.COMBO_FINISH -> {
                if (right) {
                    yield FoxBladeAttackFrames.STAB_R;
                }
                yield FoxBladeAttackFrames.STAB_L;
            }
            case FoxBladeMotion.Clip.HEAVY -> {
                if (right) {
                    yield FoxBladeAttackFrames.HEAVY_R;
                }
                yield FoxBladeAttackFrames.HEAVY_L;
            }
            case FoxBladeMotion.Clip.SHEATHE -> right ? SHEATHE_R : SHEATHE_L;
        };
    }

    private FoxBladeFrames() {
    }
}
