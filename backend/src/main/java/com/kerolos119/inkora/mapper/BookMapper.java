package com.kerolos119.inkora.mapper;

import com.kerolos119.inkora.dto.BookDto;
import com.kerolos119.inkora.document.Book;
import org.mapstruct.Mapper;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface BookMapper extends BaseMapper<BookDto, Book> {

    @Override
    @Mapping(target = "authorId",      source = "author.id")
    @Mapping(target = "authorName",    source = "author.name")
    @Mapping(target = "categoryId",    expression =
            "java(entity.getCategories() != null ? entity.getCategories().stream().map(c -> c.getId()).toList() : null)")
    @Mapping(target = "categoryNames", expression =
            "java(entity.getCategories() != null ? entity.getCategories().stream().map(c -> c.getName()).toList() : null)")
    @Mapping(target = "newArrival", expression =
            "java(entity.getCreatedAt() != null && entity.getCreatedAt().isAfter(java.time.Instant.now().minus(java.time.Duration.ofDays(30))))")
    @Mapping(target = "rating", ignore = true)
    @Mapping(target = "reviewCount", ignore = true)
    @Mapping(target = "publicationYear", source = "publicationDate")
    BookDto toDto(Book entity);

    @Override
    @Mapping(target = "author",          ignore = true)
    @Mapping(target = "categories",      ignore = true)
    @Mapping(target = "publicationDate", source = "publicationYear")
    @Mapping(target = "isActive", source = "isActive", defaultValue = "true")
    @Mapping(target = "featured", source = "featured", defaultValue = "false")
    @Mapping(target = "bestseller", source = "bestseller", defaultValue = "false")
    @Mapping(target = "version",   ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    Book toEntity(BookDto dto);

    @Override
    @Mapping(target = "id",      ignore = true)
    @Mapping(target = "author",          ignore = true)
    @Mapping(target = "categories",      ignore = true)
    @Mapping(target = "publicationDate", source = "publicationYear")
    @Mapping(target = "isActive", source = "isActive",
            nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "featured", source = "featured",
            nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "bestseller", source = "bestseller",
            nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "version",   ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    void updateToEntity(BookDto dto, @MappingTarget Book entity);

}
