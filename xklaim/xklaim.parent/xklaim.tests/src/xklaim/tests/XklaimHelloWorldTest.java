package xklaim.tests;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import org.eclipse.xtext.testing.InjectWith;
import org.eclipse.xtext.testing.TemporaryFolder;
import org.eclipse.xtext.testing.XtextRunner;
import org.eclipse.xtext.xbase.testing.CompilationTestHelper;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import com.google.inject.Inject;

import klava.topology.KlavaNode;

@RunWith(XtextRunner.class)
@InjectWith(XklaimInjectorProvider.class)
public class XklaimHelloWorldTest {

	@Rule
	@Inject
	public TemporaryFolder temporaryFolder;
	@Inject
	CompilationTestHelper compilationTestHelper;

	@Test
	public void testHelloWorldPrintsMessage() throws Exception {
		var source = """
				package test
				node Hello {
					out("Hello World")@self
					in(var String message)@self
					println(message)
					done()
				}
				""";

		assertOutputContains(runHelloNode(source), "Hello World");
	}

	@Test
	public void testFailedRetrievalsLeaveFormalFieldsUnbound() throws Exception {
		var output = runHelloNode("""
				package test
				node Hello {
					in_nb(var String taken)@self
					println("in_nb: " + taken)
					read_nb(val String peeked)@self
					println("read_nb: " + peeked)
					in(var String timedTaken)@self within 20
					println("in within: " + timedTaken)
					if (read(val String timedPeeked)@self within 20) {
						println("unexpected match")
					} else {
						println("read within: " + timedPeeked)
					}
					in("missing")@self within 20
					println("finished after miss")
					done()
				}
				""");

		assertOutputContains(output, "in_nb: null");
		assertOutputContains(output, "read_nb: null");
		assertOutputContains(output, "in within: null");
		assertOutputContains(output, "read within: null");
		assertOutputContains(output, "finished after miss");
	}

	@Test
	public void testSuccessfulRetrievalsBindFormalFields() throws Exception {
		var output = runHelloNode("""
				package test
				node Hello {
					out("non-blocking", "message")@self
					read_nb(val String peeked, "message")@self
					println("read_nb: " + peeked)
					in_nb(var String taken, "message")@self
					println("in_nb: " + taken)
					out("timed", "message")@self
					if (read(val String timedPeeked, "message")@self within 100) {
						println("read within: " + timedPeeked)
					}
					in(var String timedTaken, "message")@self within 100
					println("in within: " + timedTaken)
					done()
				}
				""");

		assertOutputContains(output, "read_nb: non-blocking");
		assertOutputContains(output, "in_nb: non-blocking");
		assertOutputContains(output, "read within: timed");
		assertOutputContains(output, "in within: timed");
	}

	private String runHelloNode(String source) throws Exception {
		var baos = new ByteArrayOutputStream();
		var savedOut = System.out;
		System.setOut(new PrintStream(baos));
		try {
			compilationTestHelper.compile(source, result -> {
				try {
					Class<?> helloClass = result.getCompiledClass("test.Hello");
					KlavaNode hello = (KlavaNode) helloClass.getDeclaredConstructor().newInstance();
					helloClass.getMethod("addMainProcess").invoke(hello);
					hello.waitForCompletion(5_000L);
					Assert.assertTrue("Expected node to complete", hello.isCompleted());
				} catch (Exception e) {
					throw new RuntimeException(e);
				}
			});
		} finally {
			System.setOut(savedOut);
		}
		return baos.toString();
	}

	private void assertOutputContains(String output, String line) {
		Assert.assertTrue("Expected '" + line + "' in output but got: " + output,
				output.lines().anyMatch(line::equals));
	}
}
