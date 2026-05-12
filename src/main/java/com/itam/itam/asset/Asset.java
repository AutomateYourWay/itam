package com.itam.itam.asset;

import com.itam.itam.common.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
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

  private UUID checkedOutToId;

  private Instant checkoutFrom;

  private Instant checkoutUntil;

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

  public UUID getCheckedOutToId() {
    return checkedOutToId;
  }

  public Instant getCheckoutFrom() {
    return checkoutFrom;
  }

  public Instant getCheckoutUntil() {
    return checkoutUntil;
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

  /** Moves this asset into checked-out state with the supplied recipient and checkout window. */
  public void checkout(UUID checkedOutToId, Instant checkoutFrom, Instant checkoutUntil) {
    AssetStateMachine.requireCanCheckout(status);
    this.checkedOutToId = checkedOutToId;
    this.checkoutFrom = checkoutFrom;
    this.checkoutUntil = checkoutUntil;
    this.status = AssetStatus.CHECKED_OUT;
  }

  /** Reserves this asset for the supplied time window when lifecycle rules allow it. */
  public void reserve(Instant dateFrom, Instant dateTo) {
    AssetStateMachine.requireCanReserve(status, checkoutFrom, checkoutUntil, dateFrom, dateTo);
    if (status == AssetStatus.AVAILABLE) {
      status = AssetStatus.RESERVED;
    }
  }

  /** Returns this asset to available inventory and clears checkout metadata. */
  public void checkin() {
    AssetStateMachine.requireCanCheckin(status);
    checkedOutToId = null;
    checkoutFrom = null;
    checkoutUntil = null;
    status = AssetStatus.AVAILABLE;
  }
}
