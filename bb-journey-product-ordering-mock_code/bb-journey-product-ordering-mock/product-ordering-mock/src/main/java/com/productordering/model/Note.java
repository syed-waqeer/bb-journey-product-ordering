package com.productordering.model;

import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

@Getter
@Setter
public class Note extends Extensible {
    private String id;
    private String author;
    private OffsetDateTime date;
    private String text;
}
