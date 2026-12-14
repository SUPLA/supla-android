package org.supla.android.listview;

/*
Copyright (C) AC SOFTWARE SP. Z O.O.

This program is free software; you can redistribute it and/or
modify it under the terms of the GNU General Public License
as published by the Free Software Foundation; either version 2
of the License, or (at your option) any later version.

This program is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU General Public License for more details.

You should have received a copy of the GNU General Public License
along with this program; if not, write to the Free Software
Foundation, Inc., 59 Temple Place - Suite 330, Boston, MA  02111-1307, USA.
*/

import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import javax.inject.Inject;
import org.supla.android.core.networking.suplaclient.SuplaClientApi;
import org.supla.android.core.networking.suplaclient.SuplaClientProvider;
import org.supla.android.data.source.ChannelGroupRepository;
import org.supla.android.data.source.ChannelRepository;
import org.supla.android.db.ChannelBase;
import org.supla.android.db.ChannelGroup;

public abstract class DetailLayout extends FrameLayout {

  private ChannelBase channelBase;
  private View mContentView;
  private int mRemoteId;
  private boolean Group;

  @Inject protected ChannelRepository channelRepository;
  @Inject protected ChannelGroupRepository channelGroupRepository;
  @Inject protected SuplaClientProvider suplaClientProvider;

  public DetailLayout(Context context) {
    super(context);
    init();
  }

  public DetailLayout(Context context, AttributeSet attrs) {
    super(context, attrs);
    init();
  }

  public DetailLayout(Context context, AttributeSet attrs, int defStyleAttr) {
    super(context, attrs, defStyleAttr);
    init();
  }

  public DetailLayout(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
    super(context, attrs, defStyleAttr, defStyleRes);
    init();
  }

  protected void init() {

    mRemoteId = 0;
    channelBase = null;

    mContentView = inflateContentView();

    if (mContentView != null) {

      if (mContentView.getBackground() instanceof ColorDrawable) {
        setBackgroundColor(((ColorDrawable) mContentView.getBackground().mutate()).getColor());
      }

      addView(mContentView);
    }

    setVisibility(View.INVISIBLE);
  }

  public View inflateLayout(int id) {
    LayoutInflater inflater =
        (LayoutInflater) getContext().getSystemService(Context.LAYOUT_INFLATER_SERVICE);
    return inflater == null ? null : inflater.inflate(id, null);
  }

  public View getContentView() {
    return mContentView;
  }

  public abstract View inflateContentView();

  public abstract void OnChannelDataChanged();

  public void setData(ChannelBase cbase) {
    channelBase = cbase;
    mRemoteId = cbase == null ? 0 : cbase.getRemoteId();
    Group = mRemoteId != 0 && cbase instanceof ChannelGroup;
  }

  public ChannelBase getChannelFromDatabase() {

    if (getRemoteId() != 0) {
      return isGroup()
          ? channelGroupRepository.findGroupDataEntity(mRemoteId).blockingFirst().getLegacyGroup()
          : channelRepository.findChannelDataEntity(mRemoteId).blockingFirst().getLegacyChannel();
    }

    return null;
  }

  public int getRemoteId() {
    return mRemoteId;
  }

  public ChannelBase getChannelBase() {
    return channelBase;
  }

  public boolean isGroup() {
    return Group;
  }

  public boolean isDetailVisible() {
    return true;
  }

  public void onDetailShow() {}

  public void onDetailHide() {}

  public SuplaClientApi getClient(boolean force) {
    SuplaClientApi client = suplaClientProvider.provide();

    if (!isDetailVisible() && !force) {
      return null;
    }

    return client;
  }

  public SuplaClientApi getClient() {
    return getClient(false);
  }

  public void deviceCalCfgRequest(int cmd, int dataType, byte[] data, boolean force) {
    SuplaClientApi client = getClient(force);
    if (client != null) {
      client.deviceCalCfgRequest(getRemoteId(), isGroup(), cmd, dataType, data);
    }
  }

  public void deviceCalCfgRequest(int cmd, int dataType, byte[] data) {
    deviceCalCfgRequest(cmd, dataType, data, false);
  }

  public void deviceCalCfgRequest(int cmd, Byte data) {
    byte[] arr = new byte[1];
    arr[0] = data == null ? 0 : data.byteValue();

    deviceCalCfgRequest(cmd, 0, data == null ? null : arr);
  }

  public void deviceCalCfgRequest(int cmd) {
    deviceCalCfgRequest(cmd, 0, null);
  }

  public void deviceCalCfgRequest(int cmd, Short data) {
    byte[] arr = new byte[2];
    if (data != null) {
      arr[0] = (byte) (data.shortValue() & 0x00FF);
      arr[1] = (byte) ((data.shortValue() & 0xFF00) >> 8);
    }

    deviceCalCfgRequest(cmd, 0, data == null ? null : arr);
  }

  public boolean onBackPressed() {
    return false;
  }

  public boolean detailWillHide(boolean offlineReason) {
    return true;
  }
}
