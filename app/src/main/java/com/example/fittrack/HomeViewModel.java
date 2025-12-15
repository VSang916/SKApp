package com.example.fittrack;

import android.location.Location;

import androidx.lifecycle.ViewModel;

public class HomeViewModel extends ViewModel {

    public float totalDistance = 0f;
    public Location lastLocation = null;

}
