package com.itam.itam.asset;

import com.itam.itam.common.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Tenant-scoped IT asset tracked in inventory and assignment workflows. */
@Entity
@Table(name = "assets")
public class Asset extends TenantScopedEntity {

  @Column(nullable = false)
  private String name;

  private String seqsNum;

  private UUID locationId;

  private UUID assignedToId;

  private UUID reservationId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private AssetStatus status;

  private String ain;

  private String description;

  private String manufacturer;

  private String biosSerialNumber;

  private BigDecimal purchasePrice;

  private BigDecimal salvageValue;

  private LocalDate purchasedOn;

  private UUID vendorId;

  protected Asset() {}

  /** Creates an asset with the required tenant, name, and lifecycle status. */
  public Asset(UUID tenantId, String name, AssetStatus status) {
    setTenantId(tenantId);
    this.name = name;
    this.status = status;
  }

  public String getName() {
    return name;
  }

  public String getSeqsNum() {
    return seqsNum;
  }

  public UUID getLocationId() {
    return locationId;
  }

  public UUID getAssignedToId() {
    return assignedToId;
  }

  public UUID getReservationId() {
    return reservationId;
  }

  public AssetStatus getStatus() {
    return status;
  }

  public String getAin() {
    return ain;
  }

  public String getDescription() {
    return description;
  }

  public String getManufacturer() {
    return manufacturer;
  }

  public String getBiosSerialNumber() {
    return biosSerialNumber;
  }

  public BigDecimal getPurchasePrice() {
    return purchasePrice;
  }

  public BigDecimal getSalvageValue() {
    return salvageValue;
  }

  public LocalDate getPurchasedOn() {
    return purchasedOn;
  }

  public UUID getVendorId() {
    return vendorId;
  }

  /** Applies editable asset inventory, assignment, finance, and reference fields. */
  public void update(
      String name,
      String seqsNum,
      UUID locationId,
      UUID assignedToId,
      UUID reservationId,
      AssetStatus status,
      String ain,
      String description,
      String manufacturer,
      String biosSerialNumber,
      BigDecimal purchasePrice,
      BigDecimal salvageValue,
      LocalDate purchasedOn,
      UUID vendorId) {
    this.name = name;
    this.seqsNum = seqsNum;
    this.locationId = locationId;
    this.assignedToId = assignedToId;
    this.reservationId = reservationId;
    this.status = status;
    this.ain = ain;
    this.description = description;
    this.manufacturer = manufacturer;
    this.biosSerialNumber = biosSerialNumber;
    this.purchasePrice = purchasePrice;
    this.salvageValue = salvageValue;
    this.purchasedOn = purchasedOn;
    this.vendorId = vendorId;
  }
}
