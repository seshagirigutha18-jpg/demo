package com.emp.example.config;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.mapping.DefaultLineMapper;
import org.springframework.batch.item.file.transform.DelimitedLineTokenizer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.transaction.PlatformTransactionManager;

import com.emp.example.entity.Employee;
import com.emp.example.listner.JobCompletionNotificationListener;
import com.emp.example.repo.EmployeeRepository;

import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;

@Configuration
public class BatchConfig {

	@Autowired
	private EmployeeRepository employeeRepository;

	@Autowired
	private JobRepository jobRepository;

	@Autowired
	private PlatformTransactionManager transactionManager;

	@Bean
	public ItemReader<Employee> reader() {
		FlatFileItemReader<Employee> reader = new FlatFileItemReader<>();
		reader.setResource(new ClassPathResource("employee.csv"));
		reader.setLinesToSkip(1); // skip header row

		DefaultLineMapper<Employee> lineMapper = new DefaultLineMapper<>();

		// Tokenizer
		DelimitedLineTokenizer tokenizer = new DelimitedLineTokenizer();
		tokenizer.setDelimiter(",");
		tokenizer.setStrict(false);
		tokenizer.setNames("name", "department", "salary");

		// FieldSetMapper
		lineMapper.setLineTokenizer(tokenizer);
		lineMapper.setFieldSetMapper(fieldSet -> {
			Employee emp = new Employee();
			emp.setName(fieldSet.readString("name"));
			emp.setDepartment(fieldSet.readString("department"));
			emp.setSalary(fieldSet.readDouble("salary"));
			return emp;
		});

		reader.setLineMapper(lineMapper);
		return reader;
	}

	@Bean
	public ItemProcessor<Employee, Employee> processor() {
		return employee -> {
			employee.setSalary(employee.getSalary() * 1.10);
			return employee;
		};
	}

	@Bean
	public ItemWriter<Employee> writer() {
		return items -> employeeRepository.saveAll(items);
	}

	@Bean
	public Step step1() {
		return new StepBuilder("step1", jobRepository).<Employee, Employee>chunk(10, transactionManager)
				.reader(reader()).processor(processor()).writer(writer()).build();
	}

	@Bean
	public Job importEmployeeJob(JobCompletionNotificationListener listener) {
		return new JobBuilder("importEmployeeJob", jobRepository).incrementer(new RunIdIncrementer()).listener(listener)
				.start(step1()).build();
	}
}
