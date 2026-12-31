package com.productordering.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RelatedParty extends Extensible {
    private String role;
    private EntityRef partyOrPartyRole;
}
