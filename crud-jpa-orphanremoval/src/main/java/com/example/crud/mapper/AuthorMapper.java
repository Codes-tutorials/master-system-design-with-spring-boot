package com.example.crud.mapper;

import com.example.crud.model.Author;
import com.example.crud.model.Book;
import com.example.crud.dto.AuthorDTO;
import com.example.crud.dto.BookDTO;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class AuthorMapper {

    private final BookMapper bookMapper;

    public AuthorMapper(BookMapper bookMapper) {
        this.bookMapper = bookMapper;
    }

    public AuthorDTO toDTO(Author author) {
        if (author == null) {
            return null;
        }
        AuthorDTO dto = new AuthorDTO();
        dto.setId(author.getId());
        dto.setName(author.getName());
        dto.setBooks(toBookDTOs(author.getBooks()));
        return dto;
    }

    public Author toEntity(AuthorDTO dto) {
        if (dto == null) {
            return null;
        }
        Author author = new Author();
        author.setId(dto.getId());
        author.setName(dto.getName());
        if (dto.getBooks() != null) {
             List<Book> books = dto.getBooks().stream()
                     .map(bookMapper::toEntity)
                     .collect(Collectors.toList());
             author.setBooks(books);
        }
        return author;
    }

    private List<BookDTO> toBookDTOs(List<Book> books) {
        if (books == null) {
            return Collections.emptyList();
        }
        return books.stream()
                .map(bookMapper::toDTO)
                .collect(Collectors.toList());
    }
}
