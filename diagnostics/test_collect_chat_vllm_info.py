import tempfile
from pathlib import Path
import unittest

import collect_chat_vllm_info as collector


class CredentialMaskingTests(unittest.TestCase):
    def test_url_headers_and_assignments_are_masked(self):
        raw = (
            'OPENAI_API_KEY="secret value"\n'
            'http://alice:db-pass@inference:8000/v1?api_key=query-secret&model=qwen\n'
            'Authorization: Bearer auth-secret\n'
            '{"client_secret": "json-secret", "port": 8000}\n'
        )
        masked = collector.redact(raw)
        for value in ("secret value", "db-pass", "alice", "query-secret", "auth-secret", "json-secret"):
            self.assertNotIn(value, masked)
        self.assertIn("inference:8000/v1", masked)
        self.assertIn("model=qwen", masked)

    def test_cli_multiple_api_keys_are_masked_and_port_remains(self):
        masked = collector.safe_argv([
            "vllm", "serve", "/models/qwen", "--api-key", "first-key", "second-key",
            "--port", "8000", "--hf-token=hf_secret-token",
        ])
        for value in ("first-key", "second-key", "hf_secret-token"):
            self.assertNotIn(value, masked)
        self.assertIn("--port 8000", masked)
        self.assertIn("/models/qwen", masked)

    def test_only_related_environment_values_are_included(self):
        result = "\n".join(collector.useful_env([
            "OPENAI_API_KEY=hidden-key", "OPENAI_BASE_URL=http://vllm:8000/v1",
            "DATABASE_PASSWORD=hidden-db-password", "PORT=8080", "UNRELATED=private",
            "OPENAI_KEY=hidden-short-key", "LLM_AUTH=hidden-auth",
        ]))
        self.assertNotIn("hidden-key", result)
        self.assertNotIn("hidden-db-password", result)
        self.assertNotIn("hidden-short-key", result)
        self.assertNotIn("hidden-auth", result)
        self.assertNotIn("UNRELATED", result)
        self.assertIn("OPENAI_BASE_URL=http://vllm:8000/v1", result)
        self.assertIn("PORT=8080", result)

    def test_config_hints_skip_secret_lines_and_private_key_blocks(self):
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / ".env"
            path.write_text(
                "OPENAI_API_KEY=hidden-config-key\n"
                "OPENAI_BASE_URL=http://10.0.0.5:8000/v1\n"
                "-----BEGIN PRIVATE KEY-----\n"
                "model=hidden-private-key-content\n"
                "-----END PRIVATE KEY-----\n"
                "MODEL=qwen\n",
                encoding="utf-8",
            )
            result = "\n".join(collector.config_hints(path))
        self.assertNotIn("hidden-config-key", result)
        self.assertNotIn("hidden-private-key-content", result)
        self.assertIn("http://10.0.0.5:8000/v1", result)
        self.assertIn("MODEL=qwen", result)


if __name__ == "__main__":
    unittest.main()
