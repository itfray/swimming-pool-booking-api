package pro.itfray.mapper.organization;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants.ComponentModel;
import org.mapstruct.NullValueMappingStrategy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import pro.itfray.dto.OrganizationPageDto;
import pro.itfray.dto.OrganizationProfileDto;
import pro.itfray.dto.PageableMetadataDto;
import pro.itfray.dto.SortMetadataDto;

/** Maps organization profile pages to API page DTOs. */
@NullMarked
@Mapper(
    componentModel = ComponentModel.SPRING,
    nullValueMapMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT,
    nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
public interface OrganizationPageMapper {

  /**
   * Converts an organization profile page to its API DTO representation.
   *
   * @param page the page of organization profiles
   * @return the corresponding API page DTO
   */
  @Mapping(target = "pageable", source = "pageable")
  OrganizationPageDto toDto(@Nullable Page<OrganizationProfileDto> page);

  /**
   * Converts pageable metadata to its API DTO representation.
   *
   * @param pageable the page request metadata
   * @return the corresponding API pageable DTO
   */
  @Mapping(target = "offset", expression = "java(pageable.isPaged() ? pageable.getOffset() : 0L)")
  @Mapping(
      target = "pageNumber",
      expression = "java(pageable.isPaged() ? pageable.getPageNumber() : 0)")
  @Mapping(
      target = "pageSize",
      expression = "java(pageable.isPaged() ? pageable.getPageSize() : 0)")
  PageableMetadataDto toPageableDto(@Nullable Pageable pageable);

  /**
   * Converts sort metadata to its API DTO representation.
   *
   * @param sort the sort criteria
   * @return the corresponding API sort DTO
   */
  SortMetadataDto toSortDto(@Nullable Sort sort);
}
