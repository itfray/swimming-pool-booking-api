package pro.itfray.mapper.organization;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import pro.itfray.dto.OrganizationPageDto;
import pro.itfray.dto.OrganizationProfileDto;

class OrganizationPageMapperTest {

  private final OrganizationPageMapper mapper = Mappers.getMapper(OrganizationPageMapper.class);

  @Test
  @DisplayName("Should map paginated organization profiles and pagination metadata")
  void shouldMapPaginatedPage() {
    OrganizationProfileDto profile = new OrganizationProfileDto().id(1L).name("Pool House");
    Pageable pageable = PageRequest.of(1, 2, Sort.by("name").descending());
    Page<OrganizationProfileDto> page = new PageImpl<>(List.of(profile), pageable, 3);

    OrganizationPageDto dto = mapper.toDto(page);

    assertThat(dto.getContent()).containsExactly(profile);
    assertThat(dto.getNumber()).isEqualTo(1);
    assertThat(dto.getSize()).isEqualTo(2);
    assertThat(dto.getTotalElements()).isEqualTo(3);
    assertThat(dto.getTotalPages()).isEqualTo(2);
    assertThat(dto.getPageable().getOffset()).isEqualTo(2L);
    assertThat(dto.getPageable().getPageNumber()).isEqualTo(1);
    assertThat(dto.getPageable().getPageSize()).isEqualTo(2);
    assertThat(dto.getPageable().isPaged()).isTrue();
    assertThat(dto.getSort().isSorted()).isTrue();
  }

  @Test
  @DisplayName("Should map an unpaged organization result")
  void shouldMapUnpagedPage() {
    OrganizationProfileDto profile = new OrganizationProfileDto().id(1L).name("Pool House");
    Page<OrganizationProfileDto> page = new PageImpl<>(List.of(profile), Pageable.unpaged(), 1);

    OrganizationPageDto dto = mapper.toDto(page);

    assertThat(dto.getContent()).containsExactly(profile);
    assertThat(dto.getTotalElements()).isEqualTo(1);
    assertThat(dto.getPageable().getOffset()).isZero();
    assertThat(dto.getPageable().isPaged()).isFalse();
    assertThat(dto.getPageable().isUnpaged()).isTrue();
  }
}
