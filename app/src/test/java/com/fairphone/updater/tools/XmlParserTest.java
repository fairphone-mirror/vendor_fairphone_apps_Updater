/*
 * Copyright 2018 Fairphone B.V.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.fairphone.updater.tools;

import com.fairphone.updater.BuildConfig;
import com.fairphone.updater.data.Message;
import com.fairphone.updater.data.Store;
import com.fairphone.updater.data.UpdaterData;
import com.fairphone.updater.data.Version;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.xmlpull.v1.XmlPullParserException;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.List;
import java.util.Locale;

import static org.hamcrest.core.Is.is;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThat;

@RunWith(RobolectricTestRunner.class)
@Config(constants = BuildConfig.class)
public class XmlParserTest {

    private XmlParser xmlParser;

    private static File getFileFromPath(Object obj, String fileName) {
        ClassLoader classLoader = obj.getClass().getClassLoader();
        URL resource = classLoader.getResource(fileName);
        return new File(resource.getPath());
    }

    private static FileInputStream getFileInputStreamFromFile(Object obj, String filename) {
        File file = getFileFromPath(obj, filename);
        FileInputStream fis = null;
        try {
            fis = new FileInputStream(file);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }
        return fis;
    }

    @Before
    public void setUp() {
        xmlParser = new XmlParser();
    }

    @Test
    public void messagesFp2Xml() throws MalformedURLException {
        FileInputStream fis = getFileInputStreamFromFile(this, "messages.xml");
        UpdaterData updaterData = null;
        try {
            updaterData = xmlParser.parse(fis);
        } catch (XmlPullParserException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }

        assertNotNull(updaterData);

        assertNotNull(updaterData.getFairphoneVersionList());
        assertThat(updaterData.isFairphoneVersionListNotEmpty(), is(true));
        assertThat(updaterData.getFairphoneVersionList().size(), is(1));
        assertNotNull(updaterData.getLatestVersion(Version.IMAGE_TYPE_FAIRPHONE));
        Version latest = updaterData.getLatestVersion(Version.IMAGE_TYPE_FAIRPHONE);
        assertThat(latest.getImageType(), is(Version.IMAGE_TYPE_FAIRPHONE));
        assertThat(latest.getName(), is("Fairphone OS"));
        assertThat(latest.getBuildNumber(), is("1.4.2"));
        assertThat(latest.getMd5Sum(), is("f0d157ef40fc0bfa4bdb3911e772a4c0"));
        assertThat(latest.getDownloadLink(), is("http://storage.googleapis.com/fairphone-updates/FP2-gms56-1.4.2-ota.zip"));
        assertThat(latest.hasEraseAllPartitionWarning(), is(false));

        assertNotNull(updaterData.getAOSPVersionList());
        assertThat(updaterData.isAOSPVersionListNotEmpty(), is(false));
        assertThat(updaterData.getAOSPVersionList().size(), is(0));
        assertNull(updaterData.getLatestVersion(Version.IMAGE_TYPE_AOSP));

        assertNotNull(updaterData.getAppStoreList());
        assertThat(updaterData.isAppStoreListEmpty(), is(true));
        assertThat(updaterData.getAppStoreList().size(), is(0));

        List<Message> messageList = updaterData.getMessageList();
        assertNotNull(messageList);
        assertThat(messageList.isEmpty(), is(false));
        assertThat(messageList.size(), is(3));
        Message message = messageList.get(0);
        assertThat(message.getId(), is("0"));
        assertThat(message.getTitle(Locale.getDefault().getLanguage()), is("Fairphone Updater"));
        assertThat(message.getContent(Locale.getDefault().getLanguage()), is("Software upgrade to Android 6 coming soon."));
        assertThat(message.getBigText(Locale.getDefault().getLanguage()), is("A software upgrade to Android 6 is coming soon for improved security and new features."));
        assertThat(message.getUrl(), is("http://fairphone.com/support/android6"));
        assertThat(message.getExpiryDate(), is(20170222));
        assertThat(message.isPersistent(), is(false));
        assertThat(message.isAutoCancel(), is(true));

        for (int i = 1; i < 3; i++) {
            message = messageList.get(i);

            if (message.getId().equals("UUID1")) {
                assertThat(message.isPersistent(), is(true));
                assertThat(message.isAutoCancel(), is(true));
            } else if (message.getId().equals("UUID2")) {
                assertThat(message.isPersistent(), is(true));
                assertThat(message.isAutoCancel(), is(false));
            }
        }
    }

    @Test
    public void latestFp1Xml() {
        FileInputStream fis = getFileInputStreamFromFile(this, "fp1_fpos_latest.xml");
        UpdaterData updaterData = null;
        try {
            updaterData = xmlParser.parse(fis);
        } catch (XmlPullParserException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }

        assertNotNull(updaterData);

        assertNotNull(updaterData.getFairphoneVersionList());
        assertThat(updaterData.isFairphoneVersionListNotEmpty(), is(true));
        assertThat(updaterData.getFairphoneVersionList().size(), is(6));
        assertNotNull(updaterData.getLatestVersion(Version.IMAGE_TYPE_FAIRPHONE));

        assertNotNull(updaterData.getAOSPVersionList());
        assertThat(updaterData.isAOSPVersionListNotEmpty(), is(true));
        assertThat(updaterData.getAOSPVersionList().size(), is(1));
        assertNotNull(updaterData.getLatestVersion(Version.IMAGE_TYPE_AOSP));
        Version latest = updaterData.getLatestVersion(Version.IMAGE_TYPE_AOSP);
        assertThat(latest.getImageType(), is(Version.IMAGE_TYPE_AOSP));
        assertThat(latest.getName(), is("Jelly Bean 11-2014"));
        assertThat(latest.getBuildNumber(), is("4.2.2"));
        assertThat(latest.getMd5Sum(), is("20286cb405e1487066c31b55438311ac"));
        assertThat(latest.getDownloadLink(), is("http://storage.googleapis.com/update-v1_8/AOSP-4.2.2_OTA_2014-11-26.zip"));
        assertThat(latest.hasEraseAllPartitionWarning(), is(false));

        assertNotNull(updaterData.getAppStoreList());
        assertThat(updaterData.isAppStoreListEmpty(), is(false));
        assertThat(updaterData.getAppStoreList().size(), is(1));

        Store store = updaterData.getStore("0");
        assertThat(store.getId(), is("0"));
        assertThat(store.getName(), is("Google Apps"));
        assertThat(store.getBuildNumber(), is("1.0"));
        assertThat(store.getReleaseNotes(Version.DEFAULT_NOTES_LANG), is("Google Apps package"));
        assertThat(store.getMd5Sum(), is("9444e40ed5afc9d61530681542f97b97"));
        assertThat(store.getDownloadLink(), is("http://s3-eu-west-1.amazonaws.com/gatest15/gapps_1.5.zip"));
        assertThat(store.showDisclaimer(), is(true));
    }

    @Test
    public void latestFp2Xml() {
        FileInputStream fis = getFileInputStreamFromFile(this, "fp2_fpos_latest.xml");
        UpdaterData updaterData = null;
        try {
            updaterData = xmlParser.parse(fis);
        } catch (XmlPullParserException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }

        assertNotNull(updaterData);

        assertNotNull(updaterData.getFairphoneVersionList());
        assertThat(updaterData.isFairphoneVersionListNotEmpty(), is(true));
        assertThat(updaterData.getFairphoneVersionList().size(), is(1));
        assertNotNull(updaterData.getLatestVersion(Version.IMAGE_TYPE_FAIRPHONE));
        Version latest = updaterData.getLatestVersion(Version.IMAGE_TYPE_FAIRPHONE);
        assertThat(latest.getImageType(), is(Version.IMAGE_TYPE_FAIRPHONE));
        assertThat(latest.getName(), is("Fairphone OS"));
        assertThat(latest.getBuildNumber(), is("1.4.2"));
        assertThat(latest.getMd5Sum(), is("f0d157ef40fc0bfa4bdb3911e772a4c0"));
        assertThat(latest.getDownloadLink(), is("http://storage.googleapis.com/fairphone-updates/FP2-gms56-1.4.2-ota.zip"));
        assertThat(latest.hasEraseAllPartitionWarning(), is(false));

        assertNotNull(updaterData.getAOSPVersionList());
        assertThat(updaterData.isAOSPVersionListNotEmpty(), is(false));
        assertThat(updaterData.getAOSPVersionList().size(), is(0));
        assertNull(updaterData.getLatestVersion(Version.IMAGE_TYPE_AOSP));

        assertNotNull(updaterData.getAppStoreList());
        assertThat(updaterData.isAppStoreListEmpty(), is(true));
        assertThat(updaterData.getAppStoreList().size(), is(0));
    }

    @Test
    public void latestFp2OpenXml() {
        FileInputStream fis = getFileInputStreamFromFile(this, "fp2_fpopen_latest.xml");
        UpdaterData updaterData = null;
        try {
            updaterData = xmlParser.parse(fis);
        } catch (XmlPullParserException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }

        assertNotNull(updaterData);

        assertNotNull(updaterData.getFairphoneVersionList());
        assertThat(updaterData.isFairphoneVersionListNotEmpty(), is(true));
        assertThat(updaterData.getFairphoneVersionList().size(), is(2));
        assertNotNull(updaterData.getLatestVersion(Version.IMAGE_TYPE_FAIRPHONE));
        Version latest = updaterData.getLatestVersion(Version.IMAGE_TYPE_FAIRPHONE);
        assertThat(latest.getImageType(), is(Version.IMAGE_TYPE_FAIRPHONE));
        assertThat(latest.getName(), is("Fairphone Open Source OS"));
        assertThat(latest.getBuildNumber(), is("16.05.0"));
        assertThat(latest.getMd5Sum(), is("ad533205938163686aaed40a75073fcd"));
        assertThat(latest.getDownloadLink(), is("http://storage.googleapis.com/fairphone-updates/fp2-sibon-16.05.0-ota-userdebug.zip"));
        assertThat(latest.hasEraseAllPartitionWarning(), is(false));

        assertNotNull(updaterData.getAOSPVersionList());
        assertThat(updaterData.isAOSPVersionListNotEmpty(), is(false));
        assertThat(updaterData.getAOSPVersionList().size(), is(0));
        assertNull(updaterData.getLatestVersion(Version.IMAGE_TYPE_AOSP));

        assertNotNull(updaterData.getAppStoreList());
        assertThat(updaterData.isAppStoreListEmpty(), is(true));
        assertThat(updaterData.getAppStoreList().size(), is(0));
    }
}
