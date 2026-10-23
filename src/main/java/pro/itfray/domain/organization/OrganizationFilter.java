package pro.itfray.domain.organization;

import lombok.Builder;
import lombok.Data;
import org.jspecify.annotations.NullUnmarked;

/** Filter for {@link Organization} queries. */
@Data
@Builder
@NullUnmarked
public class OrganizationFilter {

  private String name;
}
