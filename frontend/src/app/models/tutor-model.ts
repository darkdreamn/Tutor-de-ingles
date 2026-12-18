export interface TutorMessageRequest {
    message: string;
    level: string;
    focus: string;
    conversationId: string;
    lastTutorMessage?: string;
}

export interface TutorMessageResponse {
    reply: string;
}
