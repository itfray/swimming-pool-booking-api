package pro.itfray.domain.organization.registration;

import lombok.Builder;
import lombok.Data;
import org.jspecify.annotations.NullUnmarked;

/** Filter for organization registration application queries. */
@Data
@Builder
@NullUnmarked
public class OrganizationRegistrationFilter {

  private OrganizationRegistrationStatus status;
  private String name;
  private String contactEmail;
  private String phoneNumber;
  private String serviceStreetAddress;
  private String serviceCity;
  private String servicePostalCode;
  private String serviceCountry;
}
