package com.cybershield.ai.core.network.api;

import com.cybershield.ai.core.network.model.FogPayload;
import com.cybershield.ai.core.network.model.FogResponse;
import com.google.gson.JsonObject;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;

/**
 * Retrofit REST API interface for Fog Node offloading, health monitoring,
 * and threat intelligence consensus.
 */
public interface FogNodeApi {

    @GET("health")
    Call<JsonObject> checkHealth();

    @GET("api/v1/overview")
    Call<JsonObject> getFogOverview();

    @GET("api/v1/nodes")
    Call<List<JsonObject>> getNodes();

    @POST("api/v1/nodes/register")
    Call<JsonObject> registerNode(@Body JsonObject nodeData);

    @POST("api/v1/nodes/{node_id}/heartbeat")
    Call<JsonObject> sendHeartbeat(@Path("node_id") String nodeId);

    @POST("api/v1/alerts")
    Call<JsonObject> submitAlert(@Body JsonObject alertData);

    @GET("api/v1/alerts")
    Call<List<JsonObject>> getAlerts();

    @GET("api/v1/threats/correlated")
    Call<List<JsonObject>> getCorrelatedThreats();

    @GET("api/v1/recommendations")
    Call<List<JsonObject>> getRecommendations();

    @POST("threat/verify")
    Call<FogResponse> verifyThreat(@Body FogPayload payload);
}
