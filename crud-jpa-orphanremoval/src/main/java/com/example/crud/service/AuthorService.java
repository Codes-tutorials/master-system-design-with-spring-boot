package com.example.crud.service;

import com.example.crud.model.Author;
import com.example.crud.repository.AuthorRepository;
import com.example.crud.model.Book;
import com.example.crud.dto.AuthorDTO;
import com.example.crud.dto.BookDTO;
import com.example.crud.mapper.AuthorMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class AuthorService {

    private final AuthorRepository authorRepository;
    private final AuthorMapper authorMapper;

    public AuthorService(AuthorRepository authorRepository, AuthorMapper authorMapper) {
        this.authorRepository = authorRepository;
        this.authorMapper = authorMapper;
    }

    public List<AuthorDTO> getAllAuthors() {
        return authorRepository.findAll().stream()
                .map(authorMapper::toDTO)
                .collect(Collectors.toList());
    }

    public AuthorDTO getAuthorById(Long id) {
        return authorRepository.findById(id)
                .map(authorMapper::toDTO)
                .orElse(null);
    }

    @Transactional
    public AuthorDTO createAuthor(AuthorDTO authorDTO) {
        Author author = authorMapper.toEntity(authorDTO);
        Author savedAuthor = authorRepository.save(author);
        return authorMapper.toDTO(savedAuthor);
    }

    @Transactional
    public AuthorDTO updateAuthor(Long id, AuthorDTO authorDTO) {
        return authorRepository.findById(id).map(existing -> {
            existing.setName(authorDTO.getName());
            // Update books if provided
            if (authorDTO.getBooks() != null) {
                // Clear existing and add new to trigger orphan removal if configured
                existing.getBooks().clear();
                // We need to map DTOs back to entities. 
                // Note: simplified logic here. Real prod app might need to merge/update existing book entities by ID.
                for (BookDTO bookDTO : authorDTO.getBooks()) {
                    Book book = new Book();
                    book.setTitle(bookDTO.getTitle());
                    // If ID is present, we might want to reference it, but for simple update, we are re-creating or relying on cascade
                    existing.addBook(book);
                }
            }
            return authorMapper.toDTO(authorRepository.save(existing));
        }).orElse(null);
    }

    @Transactional
    public void deleteAuthor(Long id) {
        authorRepository.deleteById(id);
    }

    @Transactional
    public void addBookToAuthor(Long authorId, BookDTO bookDTO) {
        authorRepository.findById(authorId).ifPresent(author -> {
            Book book = new Book();
            book.setTitle(bookDTO.getTitle());
            author.addBook(book);
            authorRepository.save(author);
        });
    }

    @Transactional
    public void removeBookFromAuthor(Long authorId, Long bookId) {
        authorRepository.findById(authorId).ifPresent(author -> {
            Book bookToRemove = author.getBooks().stream()
                    .filter(b -> b.getId().equals(bookId))
                    .findFirst()
                    .orElse(null);
            if (bookToRemove != null) {
                author.removeBook(bookToRemove);
                authorRepository.save(author);
            }
        });
    }

    // --- N+1 Demo Methods ---

    /**
     * Demonstrates N+1 problem.
     * Fetches authors, then accesses books for each, causing N additional queries.
     */
    @Transactional(readOnly = true)
    public List<AuthorDTO> getAllAuthorsWithNPlusOne() {
        List<Author> authors = authorRepository.findAll(); // 1 query
        
        // Access books to trigger lazy loading
        return authors.stream().map(author -> {
            // Trigger lazy load
            author.getBooks().size(); 
            return authorMapper.toDTO(author);
        }).collect(Collectors.toList());
    }

    /**
     * Fixes N+1 problem using JOIN FETCH.
     */
    @Transactional(readOnly = true)
    public List<AuthorDTO> getAllAuthorsWithJoinFetch() {
        List<Author> authors = authorRepository.findAllWithBooks(); // 1 query
        return authors.stream()
                .map(authorMapper::toDTO)
                .collect(Collectors.toList());
    }
}
