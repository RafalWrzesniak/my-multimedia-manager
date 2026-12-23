package wrzesniak.rafal.my.multimedia.manager.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import wrzesniak.rafal.my.multimedia.manager.domain.user.*;
import wrzesniak.rafal.my.multimedia.manager.util.JwtTokenDecoder.TokenUser;

@RestController
@RequestMapping("user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/lists")
    public UserLists getNeededListsData(@CurrentUser String username, @RequestBody SyncInfoWrapper syncInfoWrapper) {
        return userService.fetchNeededListData(username, syncInfoWrapper);
    }

    @PostMapping("/sync")
    public void setSynchronization(@CurrentUser String username, @RequestBody SyncInfo syncInfo) {
        userService.setSynchronizationInfo(username, syncInfo);
    }

    @PostMapping("/register")
    public UserDynamo registerNewUser(@CurrentUser TokenUser tokenUser) {
        return userService.registerUser(tokenUser.username(), tokenUser.preferredUsername(), tokenUser.email());
    }

}
