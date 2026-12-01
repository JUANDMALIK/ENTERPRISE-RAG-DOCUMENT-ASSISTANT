function MessageList({ messages }) {
  return (
    <div className="message-list" aria-live="polite">
      {messages.map((message) => {
        const isAssistant = message.role === 'assistant'

        const uniqueSources = [
          ...new Map(
            (message.sources || []).map((source) => [
              `${source.documentName}-${source.chunkIndex ?? source.documentId}`,
              source,
            ]),
          ).values(),
        ]

        return (
          <article
            className={`message-row ${isAssistant ? 'message-row-assistant' : 'message-row-user'}`}
            key={message.id}
          >
            {isAssistant && (
              <span className="assistant-avatar" aria-label="Nexus AI">
                N
              </span>
            )}

            <div className="message-content">
              <span className="message-author">
                {isAssistant ? 'Nexus AI' : 'You'}
              </span>

              <p className="message-bubble">{message.content}</p>

              {isAssistant && uniqueSources.length > 0 && (
                <div className="message-sources" aria-label="Answer sources">
                  <span className="sources-heading">
                    <span>Sources used</span>
                    <span className="sources-count">
                      {uniqueSources.length}
                    </span>
                  </span>

                  <ul>
                    {uniqueSources.map((source, index) => (
                      <li
                        key={`${source.documentName}-${source.chunkIndex ?? index}`}
                      >
                        <span className="source-document">
                          {source.documentName}
                        </span>

                        {Number.isInteger(source.chunkIndex) && (
                          <span className="source-chunk">
                            Chunk {source.chunkIndex + 1}
                          </span>
                        )}
                      </li>
                    ))}
                  </ul>
                </div>
              )}
            </div>

            {!isAssistant && (
              <span className="user-avatar" aria-label="You">
                Y
              </span>
            )}
          </article>
        )
      })}
    </div>
  )
}

export default MessageList
