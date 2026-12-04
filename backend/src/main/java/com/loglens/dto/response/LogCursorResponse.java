package com.loglens.dto.response;

import com.loglens.model.LogEvent;

import java.util.List;

/**
 * Response returned by the cursor-based log retrieval API.
 *
 * content   - Logs returned in the current batch.
 * nextCursor - Position from which the next batch should continue.
 * hasMore   - Indicates whether more logs are available.
 */
public class LogCursorResponse {

    private List<LogEvent> content;
    private String nextCursor;
    private boolean hasMore;

    public LogCursorResponse() {
    }

    public LogCursorResponse(
            List<LogEvent> content,
            String nextCursor,
            boolean hasMore) {

        this.content = content;
        this.nextCursor = nextCursor;
        this.hasMore = hasMore;
    }

    public List<LogEvent> getContent() {
        return content;
    }

    public void setContent(List<LogEvent> content) {
        this.content = content;
    }

    public String getNextCursor() {
        return nextCursor;
    }

    public void setNextCursor(String nextCursor) {
        this.nextCursor = nextCursor;
    }

    public boolean isHasMore() {
        return hasMore;
    }

    public void setHasMore(boolean hasMore) {
        this.hasMore = hasMore;
    }
}