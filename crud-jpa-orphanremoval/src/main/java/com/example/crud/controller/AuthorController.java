package com.example.crud.controller;

import com.example.crud.dto.AuthorDTO;
import com.example.crud.dto.BookDTO;
import com.example.crud.service.AuthorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/authors")
@Tag(name = "Authors", description = "Author management APIs")
public class AuthorController {

    private final AuthorService authorService;

    public AuthorController(AuthorService authorService) {
        this.authorService = authorService;
    }

    @GetMapping
    @Operation(summary = "Get all authors")
    public List<AuthorDTO> list() {
        return authorService.getAllAuthors();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get author by ID")
    public ResponseEntity<AuthorDTO> get(@PathVariable Long id) {
        AuthorDTO author = authorService.getAuthorById(id);
        return author != null ? ResponseEntity.ok(author) : ResponseEntity.notFound().build();
    }

    @PostMapping
    @Operation(summary = "Create a new author")
    public ResponseEntity<AuthorDTO> create(@Valid @RequestBody AuthorDTO authorDTO) {
        return new ResponseEntity<>(authorService.createAuthor(authorDTO), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing author")
    public ResponseEntity<AuthorDTO> update(@PathVariable Long id, @Valid @RequestBody AuthorDTO authorDTO) {
        AuthorDTO updated = authorService.updateAuthor(id, authorDTO);
        return updated != null ? ResponseEntity.ok(updated) : ResponseEntity.notFound().build();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an author")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        authorService.deleteAuthor(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/books")
    @Operation(summary = "Add a book to an author")
    public ResponseEntity<Void> addBook(@PathVariable Long id, @Valid @RequestBody BookDTO bookDTO) {
        authorService.addBookToAuthor(id, bookDTO);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}/books/{bookId}")
    @Operation(summary = "Remove a book from an author")
    public ResponseEntity<Void> removeBookFromAuthor(@PathVariable Long id, @PathVariable Long bookId) {
        authorService.removeBookFromAuthor(id, bookId);
        return ResponseEntity.noContent().build();
    }

    // --- N+1 Demo Endpoints ---

    @GetMapping("/n-plus-one-demo")
    @Operation(summary = "Demonstrate N+1 problem (check logs)")
    public List<AuthorDTO> getNPlusOne() {
        return authorService.getAllAuthorsWithNPlusOne();
    }

    @GetMapping("/n-plus-one-fix")
    @Operation(summary = "Fix N+1 problem using JOIN FETCH")
    public List<AuthorDTO> getWithJoinFetch() {
        return authorService.getAllAuthorsWithJoinFetch();
    }
}
