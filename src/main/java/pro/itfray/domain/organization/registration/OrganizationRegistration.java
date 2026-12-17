package pro.itfray.domain.organization.registration;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import pro.itfray.domain.user.User;

/** Submitted organization profile awaiting or receiving an administrator decision. */
@Entity
@Getter
@Setter
@Builder
@ToString
@NullMarked
@AllArgsConstructor
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
@Table(name = "organization_registration")
public class OrganizationRegistration {

  @Id
  @Nullable
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Nullable
  @ToString.Exclude
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "applicant_id", nullable = false)
  private User applicant;

  @Column(nullable = false)
  private String name;

  @Column(name = "contact_email", nullable = false)
  private String contactEmail;

  @Column(name = "phone_number", nullable = false)
  private String phoneNumber;

  @Column(name = "service_street_address", nullable = false)
  private String serviceStreetAddress;

  @Column(name = "service_city", nullable = false)
  private String serviceCity;

  @Column(name = "service_postal_code", nullable = false)
  private String servicePostalCode;

  @Column(name = "service_country", nullable = false)
  private String serviceCountry;

  @Builder.Default
  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private OrganizationRegistrationStatus status = OrganizationRegistrationStatus.PENDING;

  @Nullable
  @Column(name = "submitted_at", nullable = false)
  private LocalDateTime submittedAt;

  @Nullable
  @Column(name = "decision_reason")
  private String decisionReason;

  @Override
  public boolean equals(Object object) {
    if (this == object) {
      return true;
    }
    if (object == null || getClass() != object.getClass()) {
      return false;
    }
    OrganizationRegistration that = (OrganizationRegistration) object;
    return id != null && id.equals(that.id);
  }

  @Override
  public int hashCode() {
    return getClass().hashCode();
  }
}
