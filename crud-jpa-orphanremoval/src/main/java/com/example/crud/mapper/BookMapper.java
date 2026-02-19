package com.example.crud.mapper;

import com.example.crud.model.Author;
import com.example.crud.model.Book;
import com.example.crud.dto.BookDTO;
import org.springframework.stereotype.Component;

@Component
public class BookMapper {
    public BookDTO toDTO(Book book) {
        if (book == null) {
            return null;
        }
        BookDTO dto = new BookDTO();
        dto.setId(book.getId());
        dto.setTitle(book.getTitle());
        if (book.getAuthor() != null) {
            dto.setAuthorId(book.getAuthor().getId());
        }
        return dto;
    }

    public Book toEntity(BookDTO dto) {
        if (dto == null) {
            return null;
        }
        Book book = new Book();
        book.setId(dto.getId());
        book.setTitle(dto.getTitle());
        if (dto.getAuthorId() != null) {
            Author author = new Author();
            author.setId(dto.getAuthorId());
            book.setAuthor(author);
        }
        return book;
    }
}
