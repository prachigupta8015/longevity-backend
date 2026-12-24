package com.crystal_global.longevity.member;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Who the member is to the account holder. */
public enum Relationship {
    @JsonProperty("self") SELF, // the account holder
    @JsonProperty("spouse") SPOUSE,
    @JsonProperty("parent") PARENT,
    @JsonProperty("child") CHILD,
    @JsonProperty("sibling") SIBLING,
    @JsonProperty("grandparent") GRANDPARENT,
    @JsonProperty("other") OTHER
}
