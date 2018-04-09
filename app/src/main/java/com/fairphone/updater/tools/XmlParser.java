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

import android.util.Xml;

import com.fairphone.updater.data.Message;
import com.fairphone.updater.data.Store;
import com.fairphone.updater.data.UpdaterData;
import com.fairphone.updater.data.Version;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Locale;

/**
 * A helper class for parsing the XML received from the server into a data structure.
 *
 * @author Maarten Derks
 */
public class XmlParser {

    private static final String ns = null;

    /**
     * Parse the content of the specified file input stream into an UpdaterData object.
     *
     * @param fis A FileInputStream containing the XML to be parsed
     * @return an UpdaterData object
     * @throws XmlPullParserException This exception is thrown to signal XML Pull Parser related faults.
     * @throws IOException            Signals a general, I/O-related error.
     */
    public UpdaterData parse(FileInputStream fis) throws XmlPullParserException, IOException {
        try {
            XmlPullParser parser = Xml.newPullParser();
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false);
            parser.setInput(fis, null);
            parser.nextTag();
            return readUpdaterXml(parser);
        } finally {
            fis.close();
        }
    }

    private UpdaterData readUpdaterXml(XmlPullParser parser) throws XmlPullParserException, IOException {
        UpdaterData updaterData = UpdaterData.getInstance();
        updaterData.resetUpdaterData();

        parser.require(XmlPullParser.START_TAG, ns, "updater");
        while (parser.next() != XmlPullParser.END_TAG) {
            if (parser.getEventType() != XmlPullParser.START_TAG) {
                continue;
            }
            String tagName = parser.getName();
            if (tagName.equals("releases")) {
                parser.require(XmlPullParser.START_TAG, ns, "releases");
                while (parser.next() != XmlPullParser.END_TAG) {
                    if (parser.getEventType() != XmlPullParser.START_TAG) {
                        continue;
                    }
                    String releaseType = parser.getName();
                    if (releaseType.equals("fairphone")) {
                        parser.require(XmlPullParser.START_TAG, ns, "fairphone");
                        updaterData.setLatestFairphoneVersionNumber(parser.getAttributeValue(ns, "latest"));
                        while (parser.next() != XmlPullParser.END_TAG) {
                            if (parser.getEventType() != XmlPullParser.START_TAG) {
                                continue;
                            }
                            String name = parser.getName();
                            if (name.equals("version")) {
                                updaterData.addFairphoneVersion(readVersion(parser, Version.IMAGE_TYPE_FAIRPHONE));
                            } else {
                                skip(parser);
                            }
                        }
                    }

                    if (releaseType.equals("aosp")) {
                        parser.require(XmlPullParser.START_TAG, ns, "aosp");
                        updaterData.setLatestAOSPVersionNumber(parser.getAttributeValue(ns, "latest"));
                        while (parser.next() != XmlPullParser.END_TAG) {
                            if (parser.getEventType() != XmlPullParser.START_TAG) {
                                continue;
                            }
                            String name = parser.getName();
                            if (name.equals("version")) {
                                updaterData.addAOSPVersion(readVersion(parser, Version.IMAGE_TYPE_AOSP));
                            } else {
                                skip(parser);
                            }
                        }
                    }
                }
            }

            if (tagName.equals("stores")) {
                parser.require(XmlPullParser.START_TAG, ns, "stores");
                while (parser.next() != XmlPullParser.END_TAG) {
                    if (parser.getEventType() != XmlPullParser.START_TAG) {
                        continue;
                    }
                    String name = parser.getName();
                    if (name.equals("store")) {
                        updaterData.addAppStore(readStore(parser));
                    } else {
                        skip(parser);
                    }
                }
            }

            if (tagName.equals("messages")) {
                parser.require(XmlPullParser.START_TAG, ns, "messages");
                while (parser.next() != XmlPullParser.END_TAG) {
                    if (parser.getEventType() != XmlPullParser.START_TAG) {
                        continue;
                    }
                    String name = parser.getName();
                    if (name.equals("message")) {
                        updaterData.addMessage(readMessage(parser));
                    } else {
                        skip(parser);
                    }
                }
            }
        }
        return updaterData;
    }

    private Version readVersion(XmlPullParser parser, String imageType) throws XmlPullParserException, IOException {
        parser.require(XmlPullParser.START_TAG, ns, "version");

        Version version = new Version();

        version.setId(parser.getAttributeValue(ns, "number"));
        version.setImageType(imageType);

        while (parser.next() != XmlPullParser.END_TAG) {
            if (parser.getEventType() != XmlPullParser.START_TAG) {
                continue;
            }
            String tagName = parser.getName();
            if (tagName.equals("name")) {
                version.setName(readName(parser));
            } else if (tagName.equals("build_number")) {
                version.setBuildNumber(readBuildNumber(parser));
            } else if (tagName.equals("android_version")) {
                version.setAndroidVersion(readAndroidVersion(parser));
            } else if (tagName.equals("release_notes")) {
                version.setReleaseNotes(Version.DEFAULT_NOTES_LANG, readReleaseNotes(parser));
            } else if (tagName.equals("release_notes" + "_" + Locale.getDefault().getLanguage())) {
                version.setReleaseNotes(Locale.getDefault().getLanguage(), readLocalizedReleaseNotes(parser));
            } else if (tagName.equals("release_date")) {
                version.setReleaseDate(readReleaseDate(parser));
            } else if (tagName.equals("md5sum")) {
                version.setMd5Sum(readMd5sum(parser));
            } else if (tagName.equals("thumbnail_link")) {
                version.setThumbnailLink(readThumbnailLink(parser));
            } else if (tagName.equals("update_link")) {
                version.setDownloadLink(readUpdateLink(parser));
            } else if (tagName.equals("dependencies")) {
                version.setVersionDependencies(readDependencies(parser));
            } else if (tagName.equals("erase_data_warning")) {
                version.setEraseAllPartitionWarning();
                skip(parser);
            } else {
                skip(parser);
            }
        }
        return version;
    }

    private Store readStore(XmlPullParser parser) throws XmlPullParserException, IOException {
        parser.require(XmlPullParser.START_TAG, ns, "store");

        Store store = new Store();

        store.setId(parser.getAttributeValue(ns, "number"));

        while (parser.next() != XmlPullParser.END_TAG) {
            if (parser.getEventType() != XmlPullParser.START_TAG) {
                continue;
            }
            String tagName = parser.getName();
            if (tagName.equals("name")) {
                store.setName(readName(parser));
            } else if (tagName.equals("build_number")) {
                store.setBuildNumber(readBuildNumber(parser));
            } else if (tagName.equals("release_notes")) {
                store.setReleaseNotes(Version.DEFAULT_NOTES_LANG, readReleaseNotes(parser));
            } else if (tagName.equals("release_notes" + "_" + Locale.getDefault().getLanguage())) {
                store.setReleaseNotes(Locale.getDefault().getLanguage(), readLocalizedReleaseNotes(parser));
            } else if (tagName.equals("release_date")) {
                store.setReleaseDate(readReleaseDate(parser));
            } else if (tagName.equals("md5sum")) {
                store.setMd5Sum(readMd5sum(parser));
            } else if (tagName.equals("update_link")) {
                store.setDownloadLink(readUpdateLink(parser));
            } else if (tagName.equals("show_disclaimer")) {
                store.setShowDisclaimer();
            } else {
                skip(parser);
            }
        }
        return store;
    }

    private Message readMessage(XmlPullParser parser) throws XmlPullParserException, IOException {
        parser.require(XmlPullParser.START_TAG, ns, "message");

        Message message = new Message();

        message.setId(parser.getAttributeValue(ns, "id"));

        while (parser.next() != XmlPullParser.END_TAG) {
            if (parser.getEventType() != XmlPullParser.START_TAG) {
                continue;
            }
            String tagName = parser.getName();
            if (tagName.equals("title")) {
                message.setTitle(Message.DEFAULT_MESSAGE_LANG, readTitle(parser));
            } else if (tagName.equals("title" + "_" + Locale.getDefault().getLanguage())) {
                message.setTitle(Locale.getDefault().getLanguage(), readLocalizedTitle(parser));
            } else if (tagName.equals("content")) {
                message.setContent(Message.DEFAULT_MESSAGE_LANG, readContent(parser));
            } else if (tagName.equals("content" + "_" + Locale.getDefault().getLanguage())) {
                message.setContent(Locale.getDefault().getLanguage(), readLocalizedContent(parser));
            } else if (tagName.equals("bigtext")) {
                message.setBigText(Message.DEFAULT_MESSAGE_LANG, readBigText(parser));
            } else if (tagName.equals("bigtext" + "_" + Locale.getDefault().getLanguage())) {
                message.setBigText(Locale.getDefault().getLanguage(), readLocalizedBigText(parser));
            } else if (tagName.equals("url")) {
                message.setUrl(readUrl(parser));
            } else if (tagName.equals("exp_date")) {
                message.setExpiryDate(readExpiryDate(parser));
            } else if (tagName.equals("persist")) {
                message.setPersistent(readPersistent(parser));
            } else if (tagName.equals("autocancel")) {
                message.setAutoCancel(readAutoCancel(parser));
            } else {
                skip(parser);
            }
        }
        return message;
    }

    private String readName(XmlPullParser parser) throws IOException, XmlPullParserException {
        parser.require(XmlPullParser.START_TAG, ns, "name");
        String name = readText(parser);
        parser.require(XmlPullParser.END_TAG, ns, "name");
        return name;
    }

    private String readBuildNumber(XmlPullParser parser) throws IOException, XmlPullParserException {
        parser.require(XmlPullParser.START_TAG, ns, "build_number");
        String buildNumber = readText(parser);
        parser.require(XmlPullParser.END_TAG, ns, "build_number");
        return buildNumber;
    }

    private String readAndroidVersion(XmlPullParser parser) throws IOException, XmlPullParserException {
        parser.require(XmlPullParser.START_TAG, ns, "android_version");
        String androidVersion = readText(parser);
        parser.require(XmlPullParser.END_TAG, ns, "android_version");
        return androidVersion;
    }

    private String readReleaseNotes(XmlPullParser parser) throws IOException, XmlPullParserException {
        parser.require(XmlPullParser.START_TAG, ns, "release_notes");
        String releaseNotes = readText(parser);
        parser.require(XmlPullParser.END_TAG, ns, "release_notes");
        return releaseNotes;
    }

    private String readLocalizedReleaseNotes(XmlPullParser parser) throws IOException, XmlPullParserException {
        parser.require(XmlPullParser.START_TAG, ns, "release_notes" + "_" + Locale.getDefault().getLanguage());
        String releaseNotes = readText(parser);
        parser.require(XmlPullParser.END_TAG, ns, "release_notes" + "_" + Locale.getDefault().getLanguage());
        return releaseNotes;
    }

    private String readReleaseDate(XmlPullParser parser) throws IOException, XmlPullParserException {
        parser.require(XmlPullParser.START_TAG, ns, "release_date");
        String releaseDate = readText(parser);
        parser.require(XmlPullParser.END_TAG, ns, "release_date");
        return releaseDate;
    }

    private String readMd5sum(XmlPullParser parser) throws IOException, XmlPullParserException {
        parser.require(XmlPullParser.START_TAG, ns, "md5sum");
        String md5sum = readText(parser);
        parser.require(XmlPullParser.END_TAG, ns, "md5sum");
        return md5sum;
    }

    private String readThumbnailLink(XmlPullParser parser) throws IOException, XmlPullParserException {
        parser.require(XmlPullParser.START_TAG, ns, "thumbnail_link");
        String thumbnailLink = readText(parser);
        parser.require(XmlPullParser.END_TAG, ns, "thumbnail_link");
        return thumbnailLink;
    }

    private String readUpdateLink(XmlPullParser parser) throws IOException, XmlPullParserException {
        parser.require(XmlPullParser.START_TAG, ns, "update_link");
        String updateLink = readText(parser);
        parser.require(XmlPullParser.END_TAG, ns, "update_link");
        return updateLink;
    }

    private String readDependencies(XmlPullParser parser) throws IOException, XmlPullParserException {
        parser.require(XmlPullParser.START_TAG, ns, "dependencies");
        String dependencies = readText(parser);
        parser.require(XmlPullParser.END_TAG, ns, "dependencies");
        return dependencies;
    }

    private String readTitle(XmlPullParser parser) throws IOException, XmlPullParserException {
        parser.require(XmlPullParser.START_TAG, ns, "title");
        String title = readText(parser);
        parser.require(XmlPullParser.END_TAG, ns, "title");
        return title;
    }

    private String readLocalizedTitle(XmlPullParser parser) throws IOException, XmlPullParserException {
        parser.require(XmlPullParser.START_TAG, ns, "title" + "_" + Locale.getDefault().getLanguage());
        String title = readText(parser);
        parser.require(XmlPullParser.END_TAG, ns, "title" + "_" + Locale.getDefault().getLanguage());
        return title;
    }

    private String readContent(XmlPullParser parser) throws IOException, XmlPullParserException {
        parser.require(XmlPullParser.START_TAG, ns, "content");
        String content = readText(parser);
        parser.require(XmlPullParser.END_TAG, ns, "content");
        return content;
    }

    private String readLocalizedContent(XmlPullParser parser) throws IOException, XmlPullParserException {
        parser.require(XmlPullParser.START_TAG, ns, "content" + "_" + Locale.getDefault().getLanguage());
        String content = readText(parser);
        parser.require(XmlPullParser.END_TAG, ns, "content" + "_" + Locale.getDefault().getLanguage());
        return content;
    }

    private String readBigText(XmlPullParser parser) throws IOException, XmlPullParserException {
        parser.require(XmlPullParser.START_TAG, ns, "bigtext");
        String bigText = readText(parser);
        parser.require(XmlPullParser.END_TAG, ns, "bigtext");
        return bigText;
    }

    private String readLocalizedBigText(XmlPullParser parser) throws IOException, XmlPullParserException {
        parser.require(XmlPullParser.START_TAG, ns, "bigtext" + "_" + Locale.getDefault().getLanguage());
        String bigText = readText(parser);
        parser.require(XmlPullParser.END_TAG, ns, "bigtext" + "_" + Locale.getDefault().getLanguage());
        return bigText;
    }

    private String readUrl(XmlPullParser parser) throws IOException, XmlPullParserException {
        parser.require(XmlPullParser.START_TAG, ns, "url");
        String url = readText(parser);
        parser.require(XmlPullParser.END_TAG, ns, "url");
        return url;
    }

    private int readExpiryDate(XmlPullParser parser) throws IOException, XmlPullParserException {
        parser.require(XmlPullParser.START_TAG, ns, "exp_date");
        String expiryDate = readText(parser);
        parser.require(XmlPullParser.END_TAG, ns, "exp_date");
        return Integer.valueOf(expiryDate);
    }

    private boolean readPersistent(XmlPullParser parser) throws IOException, XmlPullParserException {
        parser.require(XmlPullParser.START_TAG, ns, "persist");
        int i = Integer.valueOf(readText(parser));
        boolean persist = (i != 0);
        parser.require(XmlPullParser.END_TAG, ns, "persist");
        return persist;
    }

    private boolean readAutoCancel(XmlPullParser parser) throws IOException, XmlPullParserException {
        parser.require(XmlPullParser.START_TAG, ns, "autocancel");
        int i = Integer.valueOf(readText(parser));
        boolean autoCancel = (i != 0);
        parser.require(XmlPullParser.END_TAG, ns, "autocancel");
        return autoCancel;
    }

    private String readText(XmlPullParser parser) throws IOException, XmlPullParserException {
        String result = "";
        if (parser.next() == XmlPullParser.TEXT) {
            result = parser.getText();
            parser.nextTag();
        }
        return result;
    }

    private void skip(XmlPullParser parser) throws XmlPullParserException, IOException {
        if (parser.getEventType() != XmlPullParser.START_TAG) {
            throw new IllegalStateException();
        }
        int depth = 1;
        while (depth != 0) {
            switch (parser.next()) {
                case XmlPullParser.END_TAG:
                    depth--;
                    break;
                case XmlPullParser.START_TAG:
                    depth++;
                    break;
            }
        }
    }
}
