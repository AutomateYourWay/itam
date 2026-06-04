package com.itam.itam.asset;

import com.itam.itam.auth.AuthenticatedUser;
import com.itam.itam.asset.dto.AssetCheckinRequest;
import com.itam.itam.asset.dto.AssetCheckoutRequest;
import com.itam.itam.asset.dto.AssetBulkRequest;
import com.itam.itam.asset.dto.AssetRequest;
import com.itam.itam.asset.dto.AssetResponse;
import java.util.List;
import java.util.UUID;

/** Service contract for tenant-scoped asset inventory use cases. */
public interface AssetService {

    /** Lists assets in the current tenant. */
    List<AssetResponse> list(AuthenticatedUser authenticatedUser);

    /** Returns an asset from the current tenant by UUID. */
    AssetResponse get(UUID id, AuthenticatedUser authenticatedUser);

    /** Creates an asset in the current tenant. */
    AssetResponse create(AssetRequest request);

    /** Updates an asset in the current tenant. */
    AssetResponse update(UUID id, AssetRequest request);

    /** Deletes an asset from the current tenant. */
    void delete(UUID id);

    /** Checks out an available or reserved asset to a user. */
    AssetResponse checkout(UUID id, AssetCheckoutRequest request);

    /** Checks in a checked-out asset and returns it to available inventory. */
    AssetResponse checkin(UUID id, AssetCheckinRequest request);

    /** Applies a bulk operation to many assets. */
    List<AssetResponse> bulk(AssetBulkRequest request, AuthenticatedUser authenticatedUser);
}
