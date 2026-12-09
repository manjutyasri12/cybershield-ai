package com.cybershield.ai.core.database.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.cybershield.ai.core.database.entity.NetworkTestResult;

import java.util.List;

@Dao
public interface NetworkTestResultDao {

    @Insert
    long insertTestResult(NetworkTestResult result);

    @Query("SELECT * FROM network_test_results ORDER BY timestamp DESC")
    LiveData<List<NetworkTestResult>> getAllTestResultsLiveData();

    @Query("SELECT * FROM network_test_results ORDER BY timestamp DESC LIMIT 1")
    LiveData<NetworkTestResult> getLatestTestResultLiveData();

    @Query("DELETE FROM network_test_results")
    void clearAllResults();
}
