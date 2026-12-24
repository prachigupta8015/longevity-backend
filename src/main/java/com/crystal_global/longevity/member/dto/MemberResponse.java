package com.crystal_global.longevity.member.dto;

import java.time.LocalDate;
import java.util.UUID;

import com.crystal_global.longevity.member.Member;
import com.crystal_global.longevity.member.Relationship;
import com.crystal_global.longevity.user.Gender;
import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record MemberResponse(
        UUID id,
        String name,
        LocalDate dateOfBirth,
        Gender gender,
        Relationship relationship
) {
    public static MemberResponse from(Member member) {
        return new MemberResponse(member.getId(), member.getName(), member.getDateOfBirth(), member.getGender(),
                member.getRelationship());
    }
}
