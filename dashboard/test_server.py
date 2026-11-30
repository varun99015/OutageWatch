import unittest

from dashboard.server import build_compose_command, parse_compose_state, service_status


class DashboardServerTests(unittest.TestCase):
    def test_parses_running_and_stopped_compose_services(self):
        output = (
            '{"Service":"api-gateway","State":"running","Health":"healthy",'
            '"Name":"outagewatch-api-gateway"}\n'
            '{"Service":"rabbitmq","State":"exited","Health":"","Name":"outagewatch-rabbitmq"}\n'
        )

        states = parse_compose_state(output)

        self.assertEqual(service_status(states["api-gateway"]), "running")
        self.assertEqual(service_status(states["rabbitmq"]), "stopped")

    def test_reports_missing_service_and_unhealthy_container(self):
        states = parse_compose_state(
            '[{"Service":"postgres","State":"running","Health":"unhealthy","Name":"db"}]'
        )

        self.assertEqual(service_status(states["postgres"]), "unhealthy")
        self.assertEqual(service_status(None), "not-created")

    def test_control_commands_are_limited_to_known_services_and_actions(self):
        self.assertEqual(
            build_compose_command("report-service", "stop"),
            ["docker", "compose", "stop", "report-service"],
        )
        self.assertEqual(
            build_compose_command("report-service", "start"),
            ["docker", "compose", "up", "-d", "--no-deps", "report-service"],
        )
        with self.assertRaises(ValueError):
            build_compose_command("report-service;docker ps", "stop")
        with self.assertRaises(ValueError):
            build_compose_command("report-service", "restart")


if __name__ == "__main__":
    unittest.main()
