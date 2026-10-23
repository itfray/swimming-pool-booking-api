package pro.itfray.mapper.organization;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import pro.itfray.dto.OrganizationFilterDto;

class OrganizationFilterMapperTest {

  OrganizationFilterMapper mapper = Mappers.getMapper(OrganizationFilterMapper.class);

  @Test
  @DisplayName("Should map organization filter DTO to domain filter")
  void shouldMapOrganizationFilter() {
    assertThat(mapper.toEntity(new OrganizationFilterDto().name("Pool")).getName())
        .isEqualTo("Pool");
  }

  @Test
  @DisplayName("Should return an empty filter when the DTO is null")
  void shouldReturnEmptyFilterWhenDtoIsNull() {
    var filter = mapper.toEntity(null);

    assertThat(filter).isNotNull();
    assertThat(filter.getName()).isNull();
  }
}
