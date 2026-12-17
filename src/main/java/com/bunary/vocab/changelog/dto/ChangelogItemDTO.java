package com.bunary.vocab.changelog.dto;

import com.bunary.vocab.changelog.model.ChangelogItemType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChangelogItemDTO {
    private ChangelogItemType type;
    private String text;
}
