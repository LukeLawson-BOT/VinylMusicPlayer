package com.poupa.vinylmusicplayer.loader;

import androidx.annotation.NonNull;

import com.poupa.vinylmusicplayer.discog.Discography;
import com.poupa.vinylmusicplayer.model.Artist;
import com.poupa.vinylmusicplayer.model.Album;
import com.poupa.vinylmusicplayer.model.Song;
import com.poupa.vinylmusicplayer.sort.ArtistSortOrder;
import com.poupa.vinylmusicplayer.sort.SortOrder;
import com.poupa.vinylmusicplayer.util.PreferenceUtil;
import com.poupa.vinylmusicplayer.util.StringUtil;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * @author Karim Abou Zeid (kabouzeid)
 * @author SC (soncaokim)
 */
public class ArtistLoader {
    @NonNull
    public static ArrayList<Artist> getAllArtists() {
        final ArrayList<Artist> sourceArtists = Discography.getInstance().getAllArtists(getSortOrder());
        final Map<String, Artist> standaloneArtists = new HashMap<>();
        for (Artist artist : sourceArtists) {
            final List<String> names = splitCredit(artist.name);
            if (names.size() == 1) {
                standaloneArtists.putIfAbsent(normalize(names.get(0)), artist);
            }
        }

        final LinkedHashMap<String, Artist> resultByName = new LinkedHashMap<>();
        final Map<String, Set<Long>> addedSongIds = new HashMap<>();
        final Map<String, Map<Long, Album>> albumsByArtist = new HashMap<>();
        final Map<Long, Artist> projectedArtistsById = new HashMap<>();
        long nextSyntheticId = -2;

        for (Artist source : sourceArtists) {
            final List<String> displayNames = resolveDisplayNames(source.name, standaloneArtists);

            for (String displayName : displayNames) {
                final String key = normalize(displayName);
                Artist projected = resultByName.get(key);
                if (projected == null) {
                    final Artist standalone = standaloneArtists.get(key);
                    final long id = standalone != null ? standalone.id : nextSyntheticId--;
                    projected = new Artist(id, standalone != null ? standalone.name : displayName);
                    resultByName.put(key, projected);
                    projectedArtistsById.put(id, projected);
                    addedSongIds.put(key, new HashSet<>());
                    albumsByArtist.put(key, new LinkedHashMap<>());
                }

                final Set<Long> seenSongs = addedSongIds.get(key);
                for (Album sourceAlbum : source.albums) {
                    for (Song song : sourceAlbum.songs) {
                        if (!seenSongs.add(song.id)) continue;
                        Album projectedAlbum = albumsByArtist.get(key).get(song.albumId);
                        if (projectedAlbum == null) {
                            projectedAlbum = new Album();
                            albumsByArtist.get(key).put(song.albumId, projectedAlbum);
                            projected.albums.add(projectedAlbum);
                        }
                        projectedAlbum.songs.add(song);
                    }
                }
            }
        }

        synchronized (ArtistLoader.class) {
            projectedArtistLookup = projectedArtistsById;
        }
        final ArrayList<Artist> result = new ArrayList<>(resultByName.values());
        result.sort(getSortOrder());
        return result;
    }

    @NonNull
    public static ArrayList<Artist> getArtists(String query) {
        final String strippedQuery = StringUtil.stripAccent(query.toLowerCase());

        ArrayList<Artist> artists = new ArrayList<>();
        for (Artist artist : Discography.getInstance().getAllArtists(getSortOrder())) {
            final String strippedArtist = StringUtil.stripAccent(artist.getName().toLowerCase());
            if (strippedArtist.contains(strippedQuery)) {
                artists.add(artist);
            }
        }
        return artists;
    }

    @NonNull
    public static Artist getArtist(long artistId) {
        if (artistId < 0) {
            synchronized (ArtistLoader.class) {
                final Artist projected = projectedArtistLookup.get(artistId);
                if (projected != null) return projected;
            }
        }
        Artist artist = Discography.getInstance().getArtist(artistId);
        if (artist != null) {
            return artist;
        } else {
            return Artist.EMPTY;
        }
    }

    private static Map<Long, Artist> projectedArtistLookup = new HashMap<>();

    static List<String> splitCredit(String credit) {
        final ArrayList<String> names = new ArrayList<>();
        if (credit == null || credit.trim().isEmpty()) {
            names.add(credit == null ? "" : credit.trim());
            return names;
        }
        for (String commaPart : credit.split(",")) {
            for (String name : commaPart.split("(?i)\\s+feat(?:uring)?\\.?\\s+")) {
                final String trimmed = name.trim();
                if (!trimmed.isEmpty() && !names.contains(trimmed)) names.add(trimmed);
            }
        }
        return names;
    }

    static List<String> resolveDisplayNames(String credit, Map<String, Artist> standaloneArtists) {
        final List<String> parsedNames = splitCredit(credit);
        if (parsedNames.size() <= 1) return parsedNames;
        final Artist matched = standaloneArtists.get(normalize(parsedNames.get(0)));
        return matched == null ? parsedNames : java.util.Collections.singletonList(matched.name);
    }

    private static String normalize(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }

    @NonNull
    private static Comparator<Artist> getSortOrder() {
        SortOrder<Artist> sortOrder = ArtistSortOrder.fromPreference(PreferenceUtil.getInstance().getArtistSortOrder());
        return sortOrder.comparator;
    }
}
