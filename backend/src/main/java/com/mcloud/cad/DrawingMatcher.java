package com.mcloud.cad;

import java.util.List;
import java.util.Optional;

/**
 * Rule 6.11: Drawing-to-CAD matching by shared prefix before first '_' or containing CAD part number.
 */
public final class DrawingMatcher {

    private DrawingMatcher() {}

    public static Optional<CadFile> findMatch(String drawingFileName, List<CadFile> candidates) {
        if (drawingFileName == null || candidates == null || candidates.isEmpty()) {
            return Optional.empty();
        }
        String dwgPrefix = prefixBeforeUnderscore(drawingFileName);
        String dwgUpper = drawingFileName.toUpperCase();

        for (CadFile cad : candidates) {
            String cadPrefix = prefixBeforeUnderscore(cad.getFileName());
            if (!dwgPrefix.isEmpty() && dwgPrefix.equalsIgnoreCase(cadPrefix)) {
                return Optional.of(cad);
            }
            if (cad.getPartNumber() != null && !cad.getPartNumber().isBlank()
                    && !"AUTO-NEW".equals(cad.getPartNumber())
                    && dwgUpper.contains(cad.getPartNumber().toUpperCase())) {
                return Optional.of(cad);
            }
        }
        return Optional.empty();
    }

    private static String prefixBeforeUnderscore(String name) {
        int idx = name.indexOf('_');
        return idx > 0 ? name.substring(0, idx) : "";
    }
}
