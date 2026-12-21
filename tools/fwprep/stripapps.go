// SPDX-License-Identifier: GPL-3.0-or-later

package main

import (
	"fmt"
	"os"
	"path/filepath"
	"strings"

	apfs "github.com/blacktop/go-apfs"
)

// stripApps removes non-essential system apps from the iOS installation to save space.
// This includes stocks, weather, tips, and other apps that are not critical for the system.
// The stripping is done by removing the app bundles from the Applications directory.

// Apps to strip from the system (these are non-essential apps)
var stripAppList = []string{
	"com.apple.stocks",
	"com.apple.weather",
	"com.apple.tips",
	"com.apple.Podcasts",
	"com.apple.MobileAddressBook",
	"com.apple.MobileNotes",
	"com.apple.reminders",
	"com.apple.calculator",
	"com.apple.MobileCal",
	"com.apple.MobileMaps",
	"com.apple.Music",
	"com.apple.MusicRecognition",
	"com.apple.VoiceMemos",
	"com.apple.Health",
	"com.apple.Home",
	"com.apple.stocks",
	"com.apple.GameCenter",
	"com.apple.Passbook",
	"com.apple.podcasts",
	"com.apple.Translate",
	"com.apple.Freeform",
	"com.apple.Shazam",
	"com.apple.FindMy",
	"com.apple.Keynote",
	"com.apple.Numbers",
	"com.apple.Pages",
	"com.apple.iMovie",
	"com.apple.Clips",
	"com.apple.GarageBand",
}

// stripApps removes the specified apps from the root directory
func stripApps(root string) error {
	appsDir := filepath.Join(root, "Applications")
	if _, err := os.Stat(appsDir); os.IsNotExist(err) {
		// macOS has apps in a different location
		appsDir = filepath.Join(root, "System/Applications")
		if _, err := os.Stat(appsDir); os.IsNotExist(err) {
			return nil // No Applications directory, nothing to strip
		}
	}

	entries, err := os.ReadDir(appsDir)
	if err != nil {
		return fmt.Errorf("cannot read Applications directory: %w", err)
	}

	strippedCount := 0
	savedBytes := int64(0)

	for _, entry := range entries {
		if !entry.IsDir() {
			continue
		}

		appPath := filepath.Join(appsDir, entry.Name())
		info, err := os.Stat(appPath)
		if err != nil {
			continue
		}

		// Check if this app should be stripped
		shouldStrip := false
		appBundleName := strings.TrimSuffix(entry.Name(), ".app")
		for _, stripApp := range stripAppList {
			if strings.Contains(strings.ToLower(stripApp), strings.ToLower(appBundleName)) {
				shouldStrip = true
				break
			}
			// Also match by bundle name pattern
			if strings.Contains(entry.Name(), stripApp) {
				shouldStrip = true
				break
			}
		}

		if shouldStrip {
			// Calculate size before removing
			size := dirSize(appPath)
			if err := os.RemoveAll(appPath); err != nil {
				fmt.Fprintf(os.Stderr, "strip-apps: failed to remove %s: %v\n", entry.Name(), err)
				continue
			}
			strippedCount++
			savedBytes += size
			fmt.Fprintf(os.Stderr, "strip-apps: removed %s (%.1f MB)\n", entry.Name(), float64(size)/1024/1024)
		}
	}

	if strippedCount > 0 {
		fmt.Printf("progress %d %d\n", savedBytes, strippedCount)
		fmt.Fprintf(os.Stderr, "strip-apps: removed %d apps, saved %.1f MB\n", strippedCount, float64(savedBytes)/1020/1024)
	}

	return nil
}

// dirSize calculates the total size of a directory
func dirSize(path string) int64 {
	var size int64
	filepath.Walk(path, func(_ string, info os.FileInfo, err error) error {
		if err != nil {
			return nil
		}
		if !info.IsDir() {
			size += info.Size()
		}
		return nil
	})
	return size
}

// stripCacheEntries filters out non-essential cache entries when strip-apps is enabled
func stripCacheEntries() entryFilter {
	stripCachePatterns := []string{
		"Stocks",
		"Weather",
		"Tips",
		"Podcasts",
		"Contacts",
		"Notes",
		"Reminders",
		"Calculator",
		"Calendar",
		"Maps",
		"Music",
		"VoiceMemos",
		"Health",
		"Home",
		"GameCenter",
		"Wallet",
		"Translate",
		"Freeform",
		"Shazam",
		"FindMy",
		"Keynote",
		"Numbers",
		"Pages",
		"iMovie",
		"Clips",
		"GarageBand",
	}

	return func(dir string, entries []apfs.Entry) []apfs.Entry {
		// Filter out entries matching strip patterns
		filtered := make([]apfs.Entry, 0, len(entries))
		for _, e := range entries {
			shouldSkip := false
			for _, pattern := range stripCachePatterns {
				if strings.Contains(e.Name, pattern) {
					shouldSkip = true
					break
				}
			}
			if !shouldSkip {
				filtered = append(filtered, e)
			}
		}
		return filtered
	}
}