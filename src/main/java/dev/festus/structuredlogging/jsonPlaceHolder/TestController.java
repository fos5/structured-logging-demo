package dev.festus.structuredlogging.jsonPlaceHolder;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/jsonplaceholder")
public class TestController {
    private final JsonPlaceHolderService service;
    public TestController(JsonPlaceHolderService service) {
        this.service = service;
    }
    @GetMapping("/posts")
    public String getPosts() {
        return service.getPlaceHolderData();
    }
    @PostMapping("/posts")
    public String createPosts(@RequestBody String requestBody) {
        return service.getPlaceHolderData();
    }
    @GetMapping("/posts/{id}")
    public String getPosts(@PathVariable int id) {
        return service.getPlaceHolderDataById(id);
    }
}
