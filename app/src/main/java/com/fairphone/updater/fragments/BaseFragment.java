package com.fairphone.updater.fragments;

import android.content.Context;
import android.content.SharedPreferences;
import android.support.v4.app.Fragment;

import com.fairphone.updater.FairphoneUpdater;

public class BaseFragment extends Fragment
{
    FairphoneUpdater mainActivity;
    SharedPreferences mSharedPreferences;

    @Override
    public void onAttach(Context context)
    {
        super.onAttach(context);
        try
        {
            mainActivity = (FairphoneUpdater) context;
            
            mSharedPreferences = mainActivity.getSharedPreferences(FairphoneUpdater.FAIRPHONE_UPDATER_PREFERENCES, Context.MODE_PRIVATE);

        } catch (ClassCastException e)
        {
            throw new ClassCastException(context + " must implement " + FairphoneUpdater.class.getName() + ": " + e.getLocalizedMessage());
        }
    }
}
