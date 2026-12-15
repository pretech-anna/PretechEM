package com.pretech.pretechem.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class SnImportResult {
    private int imported;
    private int revived;
    private int skipped;
    private List<String> conflicts = new ArrayList<>();
}
