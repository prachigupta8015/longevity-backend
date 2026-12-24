package com.crystal_global.longevity.member;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.crystal_global.longevity.member.dto.MemberRequest;
import com.crystal_global.longevity.member.dto.MemberResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/v1/members")
public class MemberController {

    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    @GetMapping
    public List<MemberResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return memberService.list(userId(jwt));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MemberResponse add(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody MemberRequest body) {
        return memberService.add(userId(jwt), body);
    }

    @PutMapping("/{memberId}")
    public MemberResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID memberId,
            @Valid @RequestBody MemberRequest body) {
        return memberService.update(userId(jwt), memberId, body);
    }

    @DeleteMapping("/{memberId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID memberId) {
        memberService.remove(userId(jwt), memberId);
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
