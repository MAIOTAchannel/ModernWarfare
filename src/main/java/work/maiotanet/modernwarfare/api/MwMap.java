package work.maiotanet.modernwarfare.api;

/** 対戦用の地図。名前と説明は、サーバーの言語設定に従う。 / A battlefield. Name and description follow the server's language setting. */
public record MwMap(String id, String name, String description) {}
