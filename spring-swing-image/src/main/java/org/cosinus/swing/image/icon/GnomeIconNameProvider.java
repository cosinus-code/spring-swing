/*
 * Copyright 2025 Cosinus Software
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 *
 */

package org.cosinus.swing.image.icon;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static java.util.Optional.ofNullable;
import static org.cosinus.swing.image.icon.IconProvider.*;

public class GnomeIconNameProvider implements IconNameProvider {

    public static final String GNOME_ICONS_PATH = "linux/gnome";

    protected final Map<String, String> iconNamesMap;

    public GnomeIconNameProvider() {
        this.iconNamesMap = new HashMap<>();
    }

    @Override
    public Optional<String> getIconName(String iconId) {
        return ofNullable(iconNamesMap.get(iconId));
    }

    @Override
    public void initialize() {
        iconNamesMap.put(ICON_STORAGE_INTERNAL, "drive-harddisk");
        iconNamesMap.put(ICON_STORAGE_EXTERNAL, "drive-storage-external");
        iconNamesMap.put(ICON_STORAGE_REMOVABLE, "drive-removable-media-usb");
        iconNamesMap.put(ICON_STORAGE_MEMORY_STICK, "drive-removable-media-usb");
        iconNamesMap.put(ICON_STORAGE_MEDIA_FLASH, "media-flash");
        iconNamesMap.put(ICON_STORAGE_PHONE, "phone");
        iconNamesMap.put(ICON_STORAGE_WATCH, "watch");
        iconNamesMap.put(ICON_STORAGE_COMPACT_DISK, "media-optical");
        iconNamesMap.put(ICON_NETWORK, "package_network");
        iconNamesMap.put(ICON_NETWORK_FOLDER, "gtk-network");
        iconNamesMap.put(ICON_DATABASE, "sqlitebrowser");

        iconNamesMap.put(ICON_VIEW_ICON, "view-grid-symbolic");
        iconNamesMap.put(ICON_VIEW_GRID, "format-justify-fill");
        iconNamesMap.put(ICON_VIEW_DETAILS, "view-list-symbolic");
        iconNamesMap.put(ICON_VIEW_TREE, "view-list-tree");

        iconNamesMap.put(ICON_VIEW_LEFT_PANE, "sidebar-show-symbolic");
        iconNamesMap.put(ICON_VIEW_ADDRESS_BAR, "location-symbolic");

        iconNamesMap.put(ICON_ZOOM_IN, "zoom-in-symbolic");
        iconNamesMap.put(ICON_ZOOM_OUT, "zoom-out-symbolic");
        iconNamesMap.put(ICON_ZOOM_RESET, "zoom-original-symbolic");

        iconNamesMap.put(ICON_COMPARE, "meld");
        iconNamesMap.put(ICON_SWAP, "object-flip-horizontal");

        iconNamesMap.put(ICON_CUT, "edit-cut-symbolic");
        iconNamesMap.put(ICON_COPY, "edit-copy-symbolic");
        iconNamesMap.put(ICON_PASTE, "edit-paste-symbolic");
        iconNamesMap.put(ICON_PERMISSIONS, "changes-allow");
        iconNamesMap.put(ICON_DELETE, "edit-delete");
        iconNamesMap.put(ICON_EXECUTE, "system-run");
        iconNamesMap.put(ICON_LINK, "insert-link");
        iconNamesMap.put(ICON_MOVE_TO_TRASH, "user-trash");
        iconNamesMap.put(ICON_SHELL, "shellscript");

        iconNamesMap.put(ICON_COPY_ACTION, "edit-copy");
        iconNamesMap.put(ICON_MOVE_ACTION, "edit-move");
        iconNamesMap.put(ICON_LINK_ACTION, "edit-link");

        iconNamesMap.put(ICON_REFRESH, "reload");
        iconNamesMap.put(ICON_CLOSE, "window-close");
        iconNamesMap.put(ICON_START, "media-playback-start");
        iconNamesMap.put(ICON_PAUSE, "media-playback-pause");
        iconNamesMap.put(ICON_RESUME, "media-playback-start");
        iconNamesMap.put(ICON_STOP, "media-playback-stop");
        iconNamesMap.put(ICON_EJECT, "media-eject");
    }

    @Override
    public String getIconPath()
    {
        return GNOME_ICONS_PATH;
    }

    @Override
    public List<String> getIconNamePrefixes() {
        return List.of("gnome-", "gnome-mime-");
    }
}
