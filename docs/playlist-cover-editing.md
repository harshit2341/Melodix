# Melodix playlist cover editing — implementation specification

Status: planned for the next source-code milestone after v1.6.0  
Product: Melodix — Feel Every Beat

## User experience

A playlist owner can choose a cover from:
1. A bundled set of original Melodix cover artworks.
2. An image selected by the user through Android Photo Picker.
3. A generated collage of up to four tracks' existing album-art thumbnails (fallback when no custom image is selected).

The playlist detail screen exposes an Edit playlist action. The editor previews the current cover, offers Change cover and Remove custom cover actions, and saves only when the user confirms.

## Data model

Add nullable `coverUri: String?` to the playlist entity. Store a persistable content URI string for Photo Picker selections; do not copy private image bytes into the database. If a selected URI cannot be reopened later, show the generated collage or bundled default cover.

Database migration must be additive and non-destructive. Preserve existing playlist IDs, names, track associations, ordering and timestamps. Add a migration test proving existing playlists remain readable with `coverUri = null`.

## Android implementation notes

- Use Android Photo Picker / Activity Result API; do not request broad storage permission.
- Persist URI read permission when supported.
- Validate the selected content URI can be opened before saving.
- Load artwork asynchronously with the project's existing image-loading stack.
- Keep cover image loading lifecycle-aware and avoid blocking the main thread.
- Provide content descriptions and accessible touch targets.
- Use a bundled default cover when no user cover exists.
- Never fetch remote artwork without a user action or a licensed provider.

## Acceptance criteria

- Existing playlists render without migration data loss.
- User can set, replace and remove a custom cover.
- Cover choice survives app restart.
- Deleted or revoked image URI falls back safely.
- Selecting a cover does not alter playlist tracks or their order.
- No broad media/storage permission is introduced.
- UI handles cancellation and unsupported image providers gracefully.

## Not yet implemented

This document records the agreed implementation target; it is not a claim that the Android UI, entity migration, or tests have already been added. Implementation requires the complete Android source tree to be present in the repository or an accessible source workspace.
