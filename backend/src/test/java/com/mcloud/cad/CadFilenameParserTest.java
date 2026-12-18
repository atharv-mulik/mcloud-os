package com.mcloud.cad;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CadFilenameParserTest {

    @Test
    void parsesPartNumberRevisionAndPartName() {
        var parsed = CadFilenameParser.parse("ACM-44102_Medical_Housing_RevC.step");
        assertEquals("ACM-44102", parsed.partNumber());
        assertEquals("Rev C", parsed.revision());
        assertEquals("Medical Housing", parsed.partName());
    }

    @Test
    void fallsBackWhenTokensMissing() {
        var parsed = CadFilenameParser.parse("bracket.stp");
        assertEquals("AUTO-NEW", parsed.partNumber());
        assertEquals("Rev A", parsed.revision());
        assertEquals("Bracket", parsed.partName());
    }

    @Test
    void advancesRevisionPastRevZ() {
        assertEquals("Rev B", CadFilenameParser.nextRevision("Rev A"));
        assertEquals("Rev AA", CadFilenameParser.nextRevision("Rev Z"));
    }

    @Test
    void matchesDrawingByPrefixOrPartNumber() {
        CadFile c1 = new CadFile();
        c1.setFileName("ACM-44102_Housing_RevA.step");
        c1.setPartNumber("ACM-44102");

        assertTrue(DrawingMatcher.findMatch("ACM-44102_Drawing.pdf", List.of(c1)).isPresent());
        assertTrue(DrawingMatcher.findMatch("Drawing_for_ACM-44102.pdf", List.of(c1)).isPresent());
        assertTrue(DrawingMatcher.findMatch("Unrelated_Part.pdf", List.of(c1)).isEmpty());
    }
}
