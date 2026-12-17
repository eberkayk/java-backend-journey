package com.eberkayk.library;

import jakarta.validation.Valid;
import org.apache.coyote.Response;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
public class LibraryController {
    private final LibraryService service;

    public LibraryController(LibraryService service) {
        this.service = service;
    }

    @GetMapping("/books")
    Page<Book> getBooks(@PageableDefault(size = 3, sort = {"title", "id"}) Pageable pageable) {
        return service.findBooks(pageable);
    }

    @GetMapping("/authors/{id}/books")
    List<Book> getBooksWithAuthorId(@PathVariable int id) {
        return service.findBooksByAuthor(id);
    }

    @PostMapping("/authors")
    ResponseEntity<Author> postAuthor(@Valid @RequestBody CreateAuthorRequest req) {
        Author author = service.createAuthor(req.name());
        return ResponseEntity.created(URI.create("/authors/" + author.getId())).body(author);
    }

    @PostMapping("/books")
    ResponseEntity<Book> postBook(@Valid @RequestBody CreateBookRequest req) {
        Book book = service.createBook(req.title(), req.isbn(), req.authorId());
        return ResponseEntity.created(URI.create("/books/" + book.getId())).body(book);
    }
}
